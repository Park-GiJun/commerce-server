# M1-10. 서버를 동기 스택으로 옮긴다

> 근거: [ADR-0018](../../adr/0018-synchronous-stack-mvc-jdbc-virtual-threads.md) · [ADR-0019](../../adr/0019-openfeign-resilience4j-for-internal-queries.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md). 선행: [03](03-catalog-inventory.md). **번호는 뒤지만 04보다 먼저 한다.**
> 끝나면: `libs/shared`와 서비스 여덟이 Spring MVC · 가상 스레드 · Exposed JDBC로 돌고, `display → catalog` 조회가 OpenFeign + Resilience4j다. 04 이후의 업무 코드는 처음부터 동기 코드로 쓴다.

바꾸는 것은 실행 모델이다. 도메인 · 계약 · 스키마 · 토픽 · 공개 API는 바뀌지 않는다. `order → cart` 클라이언트는 주문 접수를 만들 때 만든다.

## 단계

- [x] 1. `libs/shared`: `TransactionPort`에서 `suspend`를 떼고 Exposed JDBC + HikariCP로, `ConstraintViolations` · `KafkaRecordFailures`를 JDBC 예외 기준으로 다시 쓴다
- [x] 2. outbox relay를 전용 스레드 하나로, 종료는 인터럽트로
- [x] 3. `GlobalExceptionHandler`를 MVC로. 상태 코드와 응답 틀은 그대로다
- [x] 4. `ServiceArchitectureSpec`: `suspend` 요구를 금지로 바꾸고 Feign 규칙(`@GetMapping`만, `url` · fallback 없음, `outbound/client` 밖 금지)을 넣는다
- [x] 5. 서비스 여덟: webmvc · JDBC 의존, 포트 · 핸들러 · WebAdapter · 리스너를 일반 `fun`으로
- [x] 6. `display → catalog`: `@FeignClient` + 서킷 브레이커, 사본 채우기 러너를 전용 스레드 하나로
- [x] 7. `config-repo`: 가상 스레드, `spring.mvc.apiversion`, `jdbc:postgresql://`, `connection-timeout`, 서킷 공통 설정
- [x] 8. 문서와 설계 그림
- [ ] 9. gateway를 `gateway-server-webmvc`로 (따로 한다. ADR-0018 "옮기는 순서" 3)
- [ ] 10. 전환 전후의 부하 비교 (아래 "확인하지 못한 것")

## 확인 기준

- `./gradlew --parallel --continue :libs:shared:test :platform:api-gateway:test`와 서비스 여덟의 `:services:<svc>-service:test`가 통과한다. 기존 테스트의 뜻은 바꾸지 않는다.
- 서버 모듈의 운영 코드에 `suspend` · `kotlinx.coroutines` · `reactor` · `io.r2dbc`가 없다 (gateway 제외).
- ADR-0018 · ADR-0019의 "확인" 가운데 gateway와 `order → cart`의 것을 뺀 나머지.

## 알아 둘 것

- **풀 지표의 이름이 바뀐다.** `r2dbc.pool.*`(태그 `name`)이 없어지고 `hikaricp.connections.*`(태그 `pool`)이 나온다. 값은 `commerce` · `commerce-read` 그대로다. 이 저장소에는 옛 이름을 쓰는 대시보드 · 알림이 없다. 홈서버의 Grafana에 있으면 고쳐야 한다.
- **잠금 대기 초과(`55`) · 문장 취소(`57014`) · 시스템 오류(`58`)의 취급이 달라졌다.** 옛 분류는 이것도 인프라 장애로 보고 끝없이 재시도했다. ADR-0018이 정한 SQLState는 `08` · `40` · `53` · `57P`라, 이제는 레코드 오류로 5회 재시도한 뒤 DLT로 간다. 교착(`40P01`) · 직렬화 실패(`40001`)는 전처럼 DLT로 가지 않고 계속 재시도한다.
- **커넥션을 기다리는 시간은 3초다** (`commerce.db.connection-timeout`). DB가 내려가 있으면 쓰기 API는 3초 뒤 500이다.
- **ADR-0019에 두 가지를 보탰다.** `disable-thread-pool: true`와 HttpClient 5의 자동 재시도 끄기다. 둘 다 없으면 ADR이 정한 것(trace 이어짐 · 4xx 제외 · 재시도 없음)이 이루어지지 않는 것을 테스트로 봤다.
- gateway는 공통 설정을 함께 읽으므로 `config-repo/api-gateway.yml`이 `spring.threads.virtual.enabled: false`와 `spring.reactor.context-propagation: auto`로 지금의 동작을 지킨다. 9에서 지운다.

## 기록

### 1~7. 전환 (2026-12-23)

- `KafkaRecordFailures`는 예외 타입 넷(`InfrastructureUnavailableException` · `SQLTransientConnectionException` · `ConnectException` · `TimeoutException`)과 SQLState `08` · `40` · `53` · `57P`를 원인 사슬 끝까지 본다. `40`은 처음에 빠져 있던 것을 교착이 DLT로 가지 않게 더했다. 진짜 PostgreSQL에서 낸 오류(연결 끊김 · 풀 대기 초과 · 교착 · 직렬화 실패 · UNIQUE 위반)를 Exposed가 싼 채로 넣어 확인했다.
- replica 풀은 접속 옵션으로 `default_transaction_read_only=on`과 `statement_timeout`을 건다. 커넥션마다 걸리므로 어느 문장에서도 빠지지 않는다.
- Exposed JDBC는 DataSource의 첫 트랜잭션에 읽기 전용 표시를 적용하지 않는다. 기동 때 메타데이터를 읽는 트랜잭션이 그 첫 번째라 업무 쿼리에는 닿지 않는다. 첫 `read { }`부터 읽기 전용인 것을 테스트로 고정했다.
- relay는 멈추라는 신호를 받으면 남은 행을 보내지 않는다. 이미 보낸 행의 `sent_at`은 인터럽트 표시를 잠시 내리고 적은 뒤 되돌린다. Exposed가 재시도 대기에서 인터럽트를 삼킬 수 있어, relay와 사본 채우기는 잠들기 전에 자기가 아직 현역인지 다시 본다.
- 없는 경로 404 · 틀린 메서드 405 · 읽을 수 없는 본문 400 · 틀린 버전 400은 WebFlux 때와 같은 응답 틀로 나간다. 클라이언트가 먼저 끊은 것은 오류로 로그하지 않는다.
- `catalog` 조회의 4xx는 503으로 바꾸지 않고 그대로 던진다. 그 밖(서킷 열림 · 연결 불가 · timeout · 5xx · 읽을 수 없는 응답)은 전처럼 `InfrastructureUnavailableException`이다.
- 설정 키 `commerce.display.catalog-client-timeout`은 없어졌다. `spring.cloud.openfeign.client.config.catalog-service`의 `connect-timeout` · `read-timeout`(3000)이 대신한다.

### 확인 (2026-12-23)

| 확인 | 결과 |
|---|---|
| 전체 테스트 | 800개 가운데 통과 799 · 실패 0 · 건너뜀 1(`HotStandbyReplicaTest`). shared 112 · gateway 18 · user 56 · catalog 260 · inventory 82 · cart 25 · order 25 · payment 25 · shipping 25 · display 172. 전환 전은 772개였고 는 것은 shared 21 · display 7이다. 한 호출로 돌리다 메모리가 모자라 여덟 모듈이 끝난 뒤 멈췄고, catalog · display는 병렬 없이 따로 돌렸다. 그 뒤 SQLState `40`을 더하고 shared만 다시 돌렸다: 119개 가운데 통과 118 · 건너뜀 1 |
| 아키텍처 규칙이 어긴 코드를 잡는가 | `display`에 쓰기 메서드와 `url`을 가진 `@FeignClient`, `suspend` 함수, `outbound/client` 밖의 Feign 사용을 잠시 넣었다. 규칙 넷이 각각 실패했다. 되돌렸다 |
| `disable-thread-pool`이 필요한가 | 빼면 4xx가 서킷에 실패로 세지고, trace가 끊기고, 예외가 `ExecutionException`에 싸인다 (테스트 셋 실패). 되돌렸다 |
| 서킷 | 5xx 열 번 뒤 열리고 `catalog`가 받은 요청 수가 늘지 않는다. 대기 시간 뒤 닫힌다. 4xx로는 열리지 않는다. 상태는 지표에만 나오고 health에는 없다 |
| 앱으로 한 바퀴 | config · discovery · gateway와 `user` · `catalog` · `inventory` · `order` · `display`를 jar로 띄웠다. 분류 · 상품 등록 → 공개 → outbox 전송(`sent_at`) → `inventory`의 재고 행, `display`의 사본. gateway를 거친 조회 200, 토큰 없는 관리자 요청 401, 중복 분류 409, 소분류가 아닌 분류 422 |
| 사본 채우기 | Eureka로 찾은 `catalog`에서 받아 `completed_at`이 찼다. 실패 0 |
| hot standby | 스트리밍 복제로 붙은 standby를 `read-url`로 주고 띄웠다. 기동 · 조회가 돌고 standby에 서비스의 커넥션이 있다. standby에 쓰면 `25006`으로 거부된다 |
| DB를 내린 채 레코드 수신 | primary를 내리고 `product.published`를 보냈다. 약 1분 동안 5초 간격으로 재시도했고 DLT는 0건이었다. DB가 돌아오자 `inventory`와 `display`가 처리했다. 그동안 replica 조회는 200이었다 |

한 바퀴는 Docker가 없어 `./dev up` 대신 embedded-postgres의 PostgreSQL 14와 Kafka 4.4.0을 임시로 띄워 했다. 마이그레이션은 `infra/db/<svc>/V*.sql`을 차례로 적용했다.

### 확인하지 못한 것

- **전환 전후의 부하 비교** (p95 · 커넥션 대기 시간). ADR-0018의 되돌리는 조건이 이것에 달려 있다. 로컬에 부하를 줄 환경이 없었다.
- `HotStandbyReplicaTest`는 Docker(Testcontainers)가 없어 건너뛰었다. 위의 hot standby 확인은 손으로 한 것이고 PostgreSQL 14다. 운영과 같은 18에서는 이 테스트를 Docker가 있는 곳에서 돌려야 한다.
- 앱을 내릴 때 relay가 보낸 행의 `sent_at`을 남기는 것은 단위 · DB 테스트로만 봤다. Windows에서는 실행 중인 앱에 정상 종료 신호를 줄 수 없었다.
- `cart` · `payment` · `shipping`은 jar로 띄워 보지 않았다 (테스트만).
- 홈서버 배포는 하지 않았다.
