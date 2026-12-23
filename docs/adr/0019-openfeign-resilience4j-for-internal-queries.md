# ADR-0019. 서비스 간 조회는 OpenFeign으로 부르고 Resilience4j 서킷 브레이커로 감싼다

- 상태: Accepted · 2026-12-23
- 관련: [ADR-0018](0018-synchronous-stack-mvc-jdbc-virtual-threads.md)(전제. 되돌리면 이 결정도 서지 않는다), [ADR-0001](0001-inherit-trading-server-skeleton.md)(OpenFeign 금지를 이 결정이 대신한다), [ADR-0002](0002-discovery-and-config-server.md), [ADR-0003](0003-order-saga-and-data-ownership.md), [F001 §4 · §6 · §8.2](../design/F001-core-commerce-loop.md), [F002 §5.5](../design/F002-display-main.md)

## 맥락
- 서비스 간 동기 호출은 조회 둘뿐이다: `order → cart`(주문 접수, F001 §8.2)와 `display → catalog`(상품 사본 채우기, F002 §5.5). 앞의 것은 아직 구현 전이고, 뒤의 것은 `@HttpExchange` + `WebClient`로 돈다.
- `order → cart`만 사용자가 기다리는 호출이다. `cart`가 느리면 주문 접수마다 timeout까지 기다렸다가 503 `CART_UNAVAILABLE`이 된다. 이미 죽은 것을 알면서도 계속 부른다.
- `display → catalog`는 배경 작업이다. timeout 3초, 실패하면 30초 뒤 같은 커서로 다시 한다.
- **Spring Cloud OpenFeign은 feature-complete다.** [공식 문서](https://docs.spring.io/spring-cloud-openfeign/reference/spring-cloud-openfeign.html)가 Spring HTTP Service Clients(`@HttpExchange`)로 옮기기를 권한다. 유지보수는 이어지고 있어 Spring Cloud 2026.0.0 BOM에 5.1.0이 들어 있다.
- 같은 BOM의 Spring Cloud CircuitBreaker 5.1.0이 Resilience4j 2.4.0과 `resilience4j-spring-boot4`를 가져온다. 버전을 따로 적지 않아도 된다.

## 결정

### OpenFeign
- **서비스 간 조회 클라이언트는 `@FeignClient`로 쓴다.** 학습 · 포트폴리오 프로젝트에서 현업에 널리 쓰이는 Feign과 서킷 브레이커의 조합을 직접 다뤄 보는 것이 이유다. 새 프로젝트의 일반적인 선택으로 권하는 것이 아니다.
- 이름은 Eureka의 서비스 이름이다: `@FeignClient(name = "cart-service", path = "/internal")`. `url`을 적지 않는다.
- **조회만 선언한다.** `@GetMapping`만 허용한다. `@PostMapping` · `@PutMapping` · `@PatchMapping` · `@DeleteMapping` · `@RequestMapping`이 Feign 인터페이스에 있으면 `ServiceArchitectureSpec`이 실패한다. 지금 `*Exchange`를 보는 테스트를 이것으로 바꾼다.
- **Feign은 `infrastructure/adapter/outbound/client` 밖으로 나가지 않는다.** application은 지금처럼 `<이름>ClientPort`만 안다. 이 경계 덕분에 나중에 `@HttpExchange`로 되돌려도 어댑터만 바뀐다.
- 인터페이스를 부르는 쪽과 받는 쪽이 공유하지 않는다. 받는 쪽 WebAdapter가 그 인터페이스를 구현하면 두 서비스가 한 타입에 묶인다.
- HTTP 구현은 Apache HttpClient 5(`feign-hc5`)로 커넥션을 다시 쓴다. trace는 `feign-micrometer`로 잇고, `X-API-Version`은 `RequestInterceptor`가 넣는다 (ADR-0006).
- **timeout은 Feign의 `connect-timeout` · `read-timeout` 한 곳에서 정한다.** 클라이언트마다 값을 명시한다. Feign의 자동 재시도는 기본값(`NEVER_RETRY`) 그대로 끈다. **HttpClient 5의 자동 재시도도 끈다**(`disableAutomaticRetries()`). 기본으로 켜져 있어 503 · 429와 일부 연결 오류에 한 번 더 부르고, Feign과 서킷은 그것을 모른다.

### Resilience4j
`spring-cloud-starter-circuitbreaker-resilience4j`와 `spring.cloud.openfeign.circuitbreaker.enabled=true`로 Feign 호출을 감싼다.

| 자리 | 서킷 브레이커 | 이유 |
|---|---|---|
| `order → cart` | **쓴다** | 사용자가 기다린다. 열려 있으면 부르지 않고 바로 503을 준다 |
| `display → catalog` | 공통 설정만 적용하고 따로 맞추지 않는다 | 30초 간격 재시도가 이미 있어 차이가 거의 없다 |
| gateway → 서비스 | 쓰지 않는다. 응답 timeout만 명시한다 | 지금은 timeout도 없다. 서킷은 그다음에 필요가 보이면 본다 |
| Kafka 리스너 · outbox relay | **쓰지 않는다** | 멈추고 다시 하는 것이 맞다. 건너뛰면 이벤트가 사라진다 (F001 §9-11, ADR-0005) |
| DB | 쓰지 않는다 | Hikari 풀과 커넥션 대기 시간이 상한이다 (ADR-0018) |
| 모의 PG | 쓰지 않는다 | 외부 호출이 아니라 순수 함수다 (F001 §9-10) |

- **fallback을 두지 않는다.** 빈 장바구니를 돌려주면 장애가 422 `CART_EMPTY`로 보인다. 실패는 실패로 알린다.
- **번역은 client 어댑터가 한다.** 서킷 열림(`CallNotPermittedException`) · 연결 실패 · timeout · 5xx를 503 `CART_UNAVAILABLE`로 바꾼다. fallback이 없으면 원인이 `NoFallbackAvailableException`에 싸여 오므로 `cause`를 본다. application은 `try` / `catch`를 쓰지 않는다.
- **4xx는 실패로 세지 않는다** (`ignore-exceptions`에 `feign.FeignException$FeignClientException`). 우리 요청이 틀린 것이지 상대가 죽은 것이 아니다. 어댑터도 503으로 바꾸지 않고 그대로 던져 500이 되게 한다.
- **TimeLimiter를 끈다** (`spring.cloud.circuitbreaker.resilience4j.disable-time-limiter=true`). 기본으로 켜져 있고 따로 정하지 않으면 1초다. Feign의 timeout과 겹쳐 둘 중 짧은 쪽이 이기고, 호출을 다른 스레드에서 돌려 MDC · trace가 끊긴다. **`disable-thread-pool=true`도 함께 둔다.** TimeLimiter만 끄면 호출은 여전히 다른 스레드에서 돌고, 예외가 `ExecutionException`에 싸여 `ignore-exceptions`가 4xx를 알아보지 못한다.
- **Retry를 두지 않는다.** 503으로 거절된 주문 접수는 `Idempotency-Key`를 남기지 않으므로(F001 §6) 클라이언트가 같은 키로 다시 보내면 된다. 서버가 또 재시도하면 느린 `cart`에 부하를 보탠다.
- **Bulkhead를 두지 않는다.** 부르는 상대가 하나라 나눌 것이 없다. 넣게 되면 세마포어 방식으로 한다. 기본값인 고정 스레드 풀 방식은 TimeLimiter와 같은 문제가 있다.

### 설정
설정은 Config Server에 둔다. 공통은 `config-repo/application.yml`, 클라이언트별 값은 부르는 서비스의 yml이다. 숫자는 시작값이고 M3 부하 테스트에서 맞춘다.

```yaml
spring:
  cloud:
    openfeign:
      circuitbreaker:
        enabled: true
      client:
        config:
          cart-service:
            connect-timeout: 500
            read-timeout: 2000
    circuitbreaker:
      resilience4j:
        disable-time-limiter: true
        disable-thread-pool: true

resilience4j:
  circuitbreaker:
    configs:
      default:
        sliding-window-type: COUNT_BASED
        sliding-window-size: 20
        minimum-number-of-calls: 10
        failure-rate-threshold: 50
        slow-call-duration-threshold: 1s
        slow-call-rate-threshold: 80
        wait-duration-in-open-state: 10s
        permitted-number-of-calls-in-half-open-state: 3
        ignore-exceptions:
          - feign.FeignException$FeignClientException
```

- 서킷의 상태는 health에 넣지 않는다. `cart`가 죽었다고 `order`가 비정상으로 보이면 안 된다. 상태와 거절 수는 지표로 본다.

## 대안
- **`@HttpExchange`를 유지하고 Resilience4j만 더한다**: Spring이 권하는 방향이고 MVC에서도 `RestClient`로 그대로 쓴다. 기술만 보면 이쪽이 낫다. Feign을 다뤄 본다는 목적을 이루지 못한다. **되돌린다면 이 안이다.**
- **어댑터에서 Resilience4j를 직접 부른다**: Spring Cloud CircuitBreaker의 기본값(TimeLimiter · 스레드 풀)을 피할 수 있고 흐름이 코드에 보인다. 클라이언트마다 감싸는 코드를 쓴다.
- **`@CircuitBreaker` 어노테이션**: 짧다. AOP 프록시라 같은 객체 안의 호출에는 걸리지 않고, 어느 예외가 어디서 번역되는지 흐려진다.
- **서킷 없이 timeout만 둔다**: 호출이 둘뿐이라 이것으로도 돈다. `cart`가 죽어 있는 동안 모든 주문 접수가 timeout만큼 기다린다.
- **`order`가 장바구니 사본을 이벤트로 받는다**: 동기 호출이 없어져 서킷도 필요 없다. 방금 담은 줄이 빠진 채 주문될 수 있다. 경계를 바꾸는 일이라 여기서 정하지 않는다 (ADR-0003).

## 결과
- `cart`가 죽으면 주문 접수가 기다리지 않고 바로 503을 준다. **주문을 받지 못하는 것은 그대로다** (ADR-0003). 서킷은 빨리 실패하게 할 뿐 가용성을 만들지 않는다.
- `cart`가 돌아와도 서킷이 닫힐 때까지 최대 10초쯤 더 503이 나간다.
- 기능이 더 늘지 않는 라이브러리에 기댄다. Spring Cloud가 OpenFeign을 트레인에서 빼면 옮겨야 한다. 고칠 곳은 client 어댑터 둘이다.
- 서킷의 상태는 인스턴스마다 따로다. 지금은 서비스마다 하나라 문제가 없다.
- 함께 고치는 문서: `CLAUDE.md`(규칙 1의 조회 클라이언트, 리뷰 체크리스트 4), F002 §6의 클라이언트 서술, M1 · M5 계획.

## 확인
- `cart`가 5xx · 연결 거부 · timeout이면 각각 503 `CART_UNAVAILABLE`이고, 주문과 `Idempotency-Key`가 남지 않는다.
- 실패가 기준을 넘으면 서킷이 열리고, 그 뒤의 주문 접수는 `cart`를 부르지 않고 503을 준다. 가짜 서버가 받은 요청 수로 본다.
- 대기 시간이 지나 `cart`가 돌아오면 서킷이 닫히고 주문이 접수된다.
- 4xx를 여러 번 받아도 서킷이 열리지 않는다.
- 장바구니가 비었을 때는 422 `CART_EMPTY`이고 503과 섞이지 않는다.
- 호출 로그와 `cart` 쪽 로그의 trace ID가 같다.

## 되돌리는 조건
- Spring Cloud가 OpenFeign의 지원을 끝내거나, 올리려는 Spring Boot와 맞는 버전이 나오지 않을 때
- ADR-0018을 되돌릴 때
