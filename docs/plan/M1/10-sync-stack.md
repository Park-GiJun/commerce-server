# M1-10. 서버를 동기 스택으로 옮긴다

> 근거: [ADR-0018](../../adr/0018-synchronous-stack-mvc-jdbc-virtual-threads.md) · [ADR-0019](../../adr/0019-openfeign-resilience4j-for-internal-queries.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md). 선행: [03](03-catalog-inventory.md). **번호는 뒤지만 04보다 먼저 한다.**
> 끝나면: gateway까지 서버 전체가 Spring MVC · 가상 스레드로 돌고, `libs/shared`와 서비스 여덟의 DB 접근이 Exposed JDBC이고, `display → catalog` 조회가 OpenFeign + Resilience4j다. 04 이후의 업무 코드는 처음부터 동기 코드로 쓴다.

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
- [x] 9. gateway를 `gateway-server-webmvc`로 (ADR-0018 "옮기는 순서" 3)
- [ ] 10. 전환 전후의 부하 비교 (아래 "확인하지 못한 것")

## 확인 기준

- `./gradlew --parallel --continue :libs:shared:test :platform:api-gateway:test`와 서비스 여덟의 `:services:<svc>-service:test`가 통과한다. 기존 테스트의 뜻은 바꾸지 않는다.
- 서버 모듈의 운영 코드에 `suspend` · `kotlinx.coroutines` · `reactor` · `io.r2dbc`가 없다.
- ADR-0018 · ADR-0019의 "확인" 가운데 `order → cart`의 것과 부하 비교(단계 10)를 뺀 나머지.

## 알아 둘 것

- **풀 지표의 이름이 바뀐다.** `r2dbc.pool.*`(태그 `name`)이 없어지고 `hikaricp.connections.*`(태그 `pool`)이 나온다. 값은 `commerce` · `commerce-read` 그대로다. 이 저장소에는 옛 이름을 쓰는 대시보드 · 알림이 없다. 홈서버의 Grafana에 있으면 고쳐야 한다.
- **잠금 대기 초과(`55`) · 문장 취소(`57014`) · 시스템 오류(`58`)의 취급이 달라졌다.** 옛 분류는 이것도 인프라 장애로 보고 끝없이 재시도했다. ADR-0018이 정한 SQLState는 `08` · `40` · `53` · `57P`라, 이제는 레코드 오류로 5회 재시도한 뒤 DLT로 간다. 교착(`40P01`) · 직렬화 실패(`40001`)는 전처럼 DLT로 가지 않고 계속 재시도한다.
- **커넥션을 기다리는 시간은 3초다** (`commerce.db.connection-timeout`). DB가 내려가 있으면 쓰기 API는 3초 뒤 500이다.
- **ADR-0019에 두 가지를 보탰다.** `disable-thread-pool: true`와 HttpClient 5의 자동 재시도 끄기다. 둘 다 없으면 ADR이 정한 것(trace 이어짐 · 4xx 제외 · 재시도 없음)이 이루어지지 않는 것을 테스트로 봤다.
- **gateway의 timeout은 연결 2초 · 응답 20초다** (`spring.http.clients`). 서비스가 정상으로 쓸 수 있는 가장 긴 시간은 커넥션 대기 3초 + 조회 문장 10초 = 13초이고, 앞의 nginx는 60초에 끊는다. 20초는 그 사이다. 넘기면 504다. 옛 gateway에는 응답 timeout이 없었다.
- **gateway의 HTTP 클라이언트(HttpClient 5)는 기본값을 쓰지 않는다.** 기본값은 503 · 429와 끊긴 연결을 스스로 다시 부르고, 응답의 쿠키를 모든 사용자가 함께 쓰는 저장소에 담고, 압축을 풀고, 서비스 하나에 커넥션을 몇 개만 연다. 넷 다 끄거나 올렸다. 재시도 · 쿠키 · 압축은 테스트가 본다.
- **gateway에 모든 라우트에 걸리는 필터를 더할 때는 `RequestHttpHeadersFilter` 빈으로 만든다.** WebMVC판에는 `GlobalFilter`와 `default-filters`가 없다. 라우트의 `filters`에 적는 방식은 라우트를 더할 때 빠뜨릴 수 있다.
- **gateway의 라우트별 지표는 `http.server.requests`의 `uri`로 본다** (ADR-0018 "결과"). 인증 · 방화벽에서 거절해 라우트에 닿지 않은 요청(400 · 401 · 403)은 `uri="UNKNOWN"`이다. 이 저장소에는 옛 지표 `spring.cloud.gateway.requests`를 쓰는 대시보드가 없다.

## 기록

### 1~7. 전환 (2026-12-23)

- `KafkaRecordFailures`는 예외 타입 넷(`InfrastructureUnavailableException` · `SQLTransientConnectionException` · `ConnectException` · `TimeoutException`)과 SQLState `08` · `40` · `53` · `57P`를 원인 사슬 끝까지 본다. `40`은 처음에 빠져 있던 것을 교착이 DLT로 가지 않게 더했다. 진짜 PostgreSQL에서 낸 오류(연결 끊김 · 풀 대기 초과 · 교착 · 직렬화 실패 · UNIQUE 위반)를 Exposed가 싼 채로 넣어 확인했다.
- replica 풀은 접속 옵션으로 `default_transaction_read_only=on`과 `statement_timeout`을 건다. 커넥션마다 걸리므로 어느 문장에서도 빠지지 않는다.
- Exposed JDBC는 DataSource의 첫 트랜잭션에 읽기 전용 표시를 적용하지 않는다. 기동 때 메타데이터를 읽는 트랜잭션이 그 첫 번째라 업무 쿼리에는 닿지 않는다. 첫 `read { }`부터 읽기 전용인 것을 테스트로 고정했다.
- relay는 멈추라는 신호를 받으면 남은 행을 보내지 않는다. 이미 보낸 행의 `sent_at`은 인터럽트 표시를 잠시 내리고 적은 뒤 되돌린다. Exposed가 재시도 대기에서 인터럽트를 삼킬 수 있어, relay와 사본 채우기는 잠들기 전에 자기가 아직 현역인지 다시 본다.
- 없는 경로 404 · 틀린 메서드 405 · 읽을 수 없는 본문 400 · 틀린 버전 400은 WebFlux 때와 같은 응답 틀로 나간다. 클라이언트가 먼저 끊은 것은 오류로 로그하지 않는다.
- `catalog` 조회의 4xx는 503으로 바꾸지 않고 그대로 던진다. 그 밖(서킷 열림 · 연결 불가 · timeout · 5xx · 읽을 수 없는 응답)은 전처럼 `InfrastructureUnavailableException`이다.
- 설정 키 `commerce.display.catalog-client-timeout`은 없어졌다. `spring.cloud.openfeign.client.config.catalog-service`의 `connect-timeout` · `read-timeout`(3000)이 대신한다.

### 1~8의 확인 (2026-12-23)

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

### 9. gateway (2026-12-23)

- 신원 헤더는 `RequestHttpHeadersFilter` 빈 하나가 맨 끝 순서로 지우고 싣는다. 테스트는 `config-repo/api-gateway.yml`의 라우트를 읽어 전부 확인하므로, 라우트를 더하면 저절로 검사 대상이 된다.
- 서블릿은 오류를 `ERROR` 디스패치로 다시 돌리고 이것이 보안 필터를 또 지난다. 이 디스패치만 통과시킨다. 막아 보니 회원 토큰으로 보낸 틀린 주소의 400이 401로 나갔다.
- Spring Security 7은 `/.well-known/oauth-protected-resource`를 토큰 없이 연다. ADR-0004가 정한 "인증 없이 통과하는 경로"가 아니라 그 필터를 체인에서 뺐다.
- 본문을 푸는 곳을 모두 껐다: gateway의 form 필터, Boot의 `FormContentFilter`, Tomcat의 파라미터 해석. multipart는 라이브러리가 스스로 끈다.
- 인스턴스 없음은 503, timeout은 504로 옮긴다 (`ProxyFailureResolver`). 그대로 두면 둘 다 500이다.
- 라이브러리는 쿼리를 풀었다가 다시 인코딩한다. 받은 원문을 그대로 넘기게 했다 (`RawQueryProxyExchange`).

| 확인 | 결과 |
|---|---|
| `:platform:api-gateway:test` | 39개 통과. 기존 18개는 테스트 클라이언트와 설정 접두사만 바꿨고 단언은 그대로다. 는 것은 21개다. 공통 `application.yml`을 읽는 다른 모듈의 테스트는 없어 다른 모듈은 돌리지 않았다 |
| 새 테스트가 어긴 코드를 잡는가 | 재시도 · 쿠키 · 압축 끄기, 본문 해석 끄기, `max-swallow-size`, 인코딩 필터 끄기, `ERROR` 디스패치, 메타데이터 필터 빼기, 대소문자 무시를 잠시 되돌렸다. 테스트 여덟이 실패했다. 재시도는 처음 쓴 테스트가 놓쳐 본문 없는 요청을 더해 고쳤고, 다시 되돌려 실패하는 것을 봤다. 모두 원래대로 돌려놓았다 |
| 옛 gateway(9f7f533)와 비교 | 두 jar를 나란히 띄워 같은 요청 390건을 보냈다. 193건은 서비스가 받은 요청과 응답이 모두 같고, 나머지는 아래 표의 차이다. 관리자 경로 우회 모양의 상태 코드, 토큰 판정, 서비스가 받은 요청 수, multipart 12MB와 form의 바이트, `X-API-Version`, 13초 걸리는 응답, trace는 같다. 1초 걸리는 요청 60개를 한꺼번에 보내면 둘 다 전부 200이고 가장 느린 것이 옛 1.23초 · 새 1.36초다 |
| Config Server · Eureka와 함께 | config · discovery · gateway를 jar로 띄우고 가짜 서비스 둘을 Eureka에 등록했다. `lb://` 라우팅과 신원 헤더 200, 회원의 관리자 경로 403, 등록되지 않은 서비스 503, 내부 경로 404, 응답 25초는 20초에 504 |
| 운영 코드에 남은 비동기 | 서버 모듈의 운영 코드와 빌드 파일에 `suspend` · `kotlinx.coroutines` · `reactor` · `webflux` · `r2dbc`가 없다 |

**옛 gateway와 달라진 것**

| 무엇 | 옛 | 새 |
|---|---|---|
| 서비스가 20초 넘게 답하지 않음 | 끝까지 기다려 200 | 504 (정한 것) |
| 서비스에 연결되지 않고 시간만 감 | 약 21초 뒤 500 | 2초 뒤 504 (정한 것) |
| 서비스가 본문을 보내다 멈춤 | 끝나지 않음 | 504 |
| 서비스가 본문을 보내다 연결을 끊음 | 잘린 200 | 500 |
| 쿼리에 인코딩하지 않은 `[` `]` · 비ASCII, 깨진 UTF-8(`%E3%28`), 이름 없는 `=v` | 200 | 400 (Tomcat이 받지 않는다). 콘솔은 `encodeURIComponent`로 보내 해당하지 않는다 |
| 쿼리의 순서와 빈 조각(`a=1&b=2&a=3`, `&&a=1`) | 이름끼리 모으고 정리한다 | 받은 그대로 |
| 주소가 틀려 400인 응답의 본문 | 비어 있다 | JSON 오류. Tomcat이 거절한 것은 HTML이고 보안 헤더가 없다 |
| 오류 본문 | `requestId`가 있다 | 없다 |
| 401의 `WWW-Authenticate` | `Bearer` | `resource_metadata`가 붙고 `error_description`의 문구가 다르다 |
| `Connection: X-User-Id`를 보냄 | 신원 헤더가 빠진 채 넘어간다 | 토큰의 `sub`가 실린다 |
| `Connection`에 이름을 적은 그 밖의 헤더 | 지운다 | 지우지 않는다 |
| 넘기는 요청의 모양 | `User-Agent` · `Accept`가 없으면 채운다. 본문 없는 POST는 chunked | 채우지 않는다. `Content-Length: 0`. 여러 `Cookie` 헤더는 하나로 합친다 |
| 서비스가 준 `X-Frame-Options` | 그대로 | `DENY`로 덮는다 (주는 서비스는 없다) |
| 회원 토큰으로 `GET /error` | 404 | 500 |
| WebSocket 업그레이드 | 넘긴다 | 보통 GET이 된다 (쓰는 곳은 없다) |

### 확인하지 못한 것

- **전환 전후의 부하 비교** (p95 · 커넥션 대기 시간). ADR-0018의 되돌리는 조건이 이것에 달려 있다. 로컬에 부하를 줄 환경이 없었다.
- `HotStandbyReplicaTest`는 Docker(Testcontainers)가 없어 건너뛰었다. 위의 hot standby 확인은 손으로 한 것이고 PostgreSQL 14다. 운영과 같은 18에서는 이 테스트를 Docker가 있는 곳에서 돌려야 한다.
- 앱을 내릴 때 relay가 보낸 행의 `sent_at`을 남기는 것은 단위 · DB 테스트로만 봤다. Windows에서는 실행 중인 앱에 정상 종료 신호를 줄 수 없었다.
- `cart` · `payment` · `shipping`은 jar로 띄워 보지 않았다 (테스트만).
- 홈서버 배포는 하지 않았다. 새 gateway를 nginx 뒤에서, 진짜 서비스 여덟과 함께 보는 것은 배포 뒤의 일이다.
- Tomcat이 받지 않는 쿼리의 400은 gateway에서만 봤다. 서비스도 Tomcat이라 옛 gateway를 지나도 서비스가 같은 400을 냈을 것으로 보지만 확인하지 않았다.
