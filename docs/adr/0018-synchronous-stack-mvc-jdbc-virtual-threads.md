# ADR-0018. 서버는 Spring MVC · JDBC · 가상 스레드의 동기 코드로 쓰고, WebFlux · 코루틴 · R2DBC를 걷어 낸다

- 상태: Accepted · 2026-12-23
- 관련: [ADR-0001](0001-inherit-trading-server-skeleton.md)(이 결정이 그 "스택의 구성" 가운데 WebFlux · 코루틴 · R2DBC와 JDBC 금지를 대신한다), [ADR-0005](0005-outbox-relay.md), [ADR-0007](0007-flyway-container-outside-apps.md), [ADR-0010](0010-read-replica-for-query-api.md), [ADR-0019](0019-openfeign-resilience4j-for-internal-queries.md)(이 결정을 전제로 한다), `CLAUDE.md` "동기 스택에서 지키는 것"

## 맥락
- 지금 서버는 WebFlux + 코루틴(`suspend`) + Exposed R2DBC다. 포트 · 핸들러 · WebAdapter가 모두 `suspend`이고, Kafka 리스너와 기동 · 종료 코드는 `runBlocking`으로 경계를 넘는다. MDC와 trace는 코루틴 문맥으로 따로 옮긴다.
- OpenFeign은 블로킹 클라이언트다. 이것을 쓰려면 부르는 쪽이 스레드를 막아도 되는 스택이어야 한다 (ADR-0019).
- JDK 25의 가상 스레드는 막힌 스레드의 비용을 크게 낮춘다. `synchronized` 안에서 막혀도 운반 스레드를 붙잡지 않는다 (JEP 491, JDK 24부터). 동시 요청을 많이 받으려고 코드를 `suspend`로 써야 할 이유가 줄었다.
- 리액티브 스택이 느리거나 불안정하다는 측정 결과는 없다. 이 결정의 이유는 성능이 아니라 코드의 단순함과 쓸 수 있는 라이브러리의 폭이다.
- `cart` · `order` · `payment` · `shipping`은 아직 골격이다. 운영 코드에서 `suspend fun`이 있는 파일은 64개이고 `catalog` · `display` · `inventory` · `user` · `libs/shared`에 있다. 네 서비스를 구현한 뒤에 바꾸면 이 수가 커진다.

## 결정

### 범위
**바꾸는 것은 프로세스 안의 실행 모델이다. 서비스 사이의 통신 규칙은 그대로다.** 다른 서비스의 상태 변경은 계속 Kafka 메시지로만 하고(F001 §4), 사가 · outbox · 멱등 소비 · 정합성 불변식(F001 §9)은 바뀌지 않는다. 동기 HTTP는 조회에만 쓴다.

| 자리 | 지금 | 바꾼 뒤 |
|---|---|---|
| 웹 | `starter-webflux`(Netty) | `starter-webmvc`(Tomcat) + `spring.threads.virtual.enabled=true` |
| 포트 · 핸들러 · WebAdapter | `suspend fun` | 일반 `fun` |
| DB | `exposed-r2dbc` · `r2dbc-pool` · `r2dbc-postgresql` | `exposed-jdbc` · HikariCP · `org.postgresql:postgresql` |
| 트랜잭션 | `suspendTransaction` | Exposed `transaction` |
| Kafka 리스너 | 일반 함수 + `runBlocking(MDCContext())` | 일반 함수. 경계가 없다 |
| outbox relay · 사본 채우기 | 코루틴 `Job` 하나 | 전용 스레드 하나 |
| gateway | `gateway-server-webflux` | `gateway-server-webmvc` |
| 서비스 간 조회 | `@HttpExchange` + `WebClient` | OpenFeign (ADR-0019) |

- `config-server` · `discovery-server`는 이미 서블릿 앱이라 바뀌지 않는다. 콘솔(`client/`)의 코루틴은 브라우저 코드이고 이 결정의 대상이 아니다.
- 서버 모듈에서 `kotlinx-coroutines-*` · `reactor-*` 직접 의존을 없앤다. 동기와 `suspend`를 섞어 두지 않는다.

### 트랜잭션
- **`TransactionPort`를 그대로 두고 `suspend`만 뗀다.** `write { }` · `read { }` · `query { }`의 뜻과 쓰는 곳은 ADR-0010 그대로다. `@Transactional`은 계속 쓰지 않는다. JDBC로 바꾸면 쓸 수 있게 되지만, primary / replica의 선택이 코드에 드러나는 지금의 방식을 잃는다.
- 트랜잭션은 스레드에 묶인다. **블록 안에서 다른 스레드로 일을 넘기지 않고, 블록 안에서 HTTP를 부르지 않는다.** 막힌 HTTP가 커넥션을 붙잡으면 풀 5개가 금방 마른다.
- 재시도는 지금처럼 1회로 고정한다.

### DB 연결
- 접속 주소는 `jdbc:postgresql://${<SVC>_DB}`로 바뀐다. env의 값(`host:port/database`)은 그대로라 배포 env는 고치지 않는다.
- 풀 크기는 5 + 5를 유지한다 (ADR-0010의 `max_connections` 계산). **가상 스레드는 동시 요청 수를 막지 않으므로 DB 앞의 상한은 Hikari 풀이다.** 커넥션을 기다리는 시간(`connection-timeout`)을 명시한다.
- replica 풀은 접속 옵션으로 `default_transaction_read_only=on`과 `statement_timeout`을 함께 건다. JDBC의 `queryTimeout`은 드라이버가 재는 시간이라 지금의 `SET STATEMENT_TIMEOUT`과 같지 않다.
- 앱에 JDBC 드라이버가 들어오지만 **서비스가 스키마를 올리지 않는다는 규칙은 그대로다** (ADR-0007). Flyway · Liquibase는 계속 넣지 않는다.

### 오류 판별
오류의 타입이 바뀌므로 아래 둘을 새로 쓴다. 틀려도 컴파일은 되고 조용히 잘못 돈다.
- `ConstraintViolations.nameOf`: `PSQLException.serverErrorMessage.constraint`에서 제약 이름을 꺼낸다.
- `KafkaRecordFailures.isInfrastructure`: R2DBC 예외 대신 JDBC 예외를 본다. 풀 대기 초과는 `SQLTransientConnectionException`이고, 연결이 끊긴 것은 일반 `PSQLException`으로 올 수 있어 **SQLState(`08` · `40` · `53` · `57P`)까지 본다.** 교착 · 직렬화 실패(`40`)는 레코드가 틀린 것이 아니라 다시 하면 되는 것이라 여기에 넣는다. 여기서 놓치면 DB 장애가 레코드 오류로 분류돼 이벤트가 DLT로 간다 (F001 §9-11 위반).

### 아키텍처 테스트
`ServiceArchitectureSpec`의 "포트의 메서드는 전부 suspend 다" · "WebAdapter 의 공개 메서드는 전부 suspend 다"를 **"운영 코드에 `suspend` · `kotlinx.coroutines` · `reactor` · `io.r2dbc`가 없다"** 로 바꾼다. 금지 기술 목록에서 OpenFeign을 빼고 `@Transactional` · 마이그레이션 라이브러리 · Reactor Kafka · Exposed DAO는 남긴다. `org.springframework.jdbc`(`JdbcTemplate`)도 금지로 남긴다. DB 접근은 Exposed DSL 하나다.

### 옮기는 순서
1. `cart` · `order` · `payment` · `shipping`의 업무 코드를 쓰기 전에 한다.
2. `libs/shared`와 서비스 여덟을 **한 번에** 바꾼다. `TransactionPort`가 `suspend`인 서비스와 아닌 서비스가 같은 모듈을 쓸 수 없다.
3. gateway는 `libs/shared`에 기대지 않으므로 그다음에 따로 바꾼다.

## 대안
- **지금 스택을 유지한다**: 고칠 것이 없고 동작이 이미 확인돼 있다. 서비스 간 조회는 `@HttpExchange`로, 서킷은 `resilience4j-kotlin`의 `suspend` 함수로 같은 일을 할 수 있다. Feign을 쓸 수 없고 `suspend` · `runBlocking` 경계가 남는다.
- **조회 클라이언트만 Feign으로 바꾸고 `Dispatchers.IO`로 감싼다**: 바꾸는 양이 가장 적다. 한 서비스에 두 실행 모델이 섞이고, 감싸는 것을 잊으면 이벤트 루프가 막힌다.
- **웹만 MVC로 바꾸고 R2DBC는 둔다**: 핸들러마다 `runBlocking`이 필요하다. 단순해지지 않는다.
- **gateway는 WebFlux로 둔다**: gateway는 DB도 업무 코드도 없어 바꿔서 얻는 것이 작고, 라우트 · 보안 설정을 다시 확인해야 한다. 서버 전체를 한 모델로 맞추려고 바꾸기로 하되 마지막에 둔다. 막히면 여기서 멈춰도 서비스 쪽 결정은 그대로 선다.
- **JPA로 바꾼다**: 동기 스택에서 흔한 선택이다. 표 정의 · 쿼리 · 왕복 테스트를 모두 다시 쓰게 되고 얻는 것이 이 결정의 목적과 다르다.

## 결과
- 코드가 위에서 아래로 읽히고 스택 트레이스가 끊기지 않는다. MDC · trace가 스레드를 따라간다. 블로킹 라이브러리를 감싸지 않고 쓴다.
- 도메인 · 계약 · DB 스키마 · 토픽 · 공개 API는 바뀌지 않는다. 콘솔도 고치지 않는다.
- 이미 도는 코드를 다시 쓴다. 테스트도 50개 파일이 `suspend`를 쓴다. 바꾸는 동안 다른 기능 작업과 충돌한다.
- `trading-server`와 골격이 갈라진다. 공통 코드를 손으로 옮기던 것(ADR-0001)이 더는 그대로 되지 않는다.
- 코루틴의 구조적 취소가 없어진다. 클라이언트가 끊어도 처리 중인 요청은 끝까지 간다. relay와 사본 채우기의 종료는 인터럽트로 직접 다룬다.
- gateway의 라우트 설정 접두사는 `spring.cloud.gateway.server.webmvc`다. **지표 `spring.cloud.gateway.requests`는 없어지고 `http.server.requests`가 대신한다.** 태그 `uri`가 실제 주소가 아니라 라우트의 `Path` 패턴(`/api/orders/**`)이라 라우트별 요청 수 · 상태 · 지연을 그대로 보고, 시계열이 주소마다 늘지 않는다. gateway가 서비스를 기다린 시간은 `http.client.requests`의 `client.name`(서비스의 호스트 이름)으로 가른다. 따로 만드는 지표는 없다.
- 함께 고치는 문서: `CLAUDE.md`(스택, "동기 스택에서 지키는 것", Kafka 리스너, 내부 구조, 리뷰 체크리스트 4), ADR-0001 · 0007 · 0010의 R2DBC 서술, F002 §6, M1 · M5 계획, `README.md`, `docs/diagrams`.

## 확인
- 서비스마다 기존 테스트가 뜻을 바꾸지 않고 통과한다.
- `HotStandbyReplicaTest`가 JDBC로 통과한다: replica에 읽기 · 쓰기 트랜잭션이 열리지 않고 쓰기가 거부된다.
- DB를 내린 채 Kafka 레코드를 받으면 DLT로 가지 않고, DB가 돌아오면 처리된다.
- outbox relay가 도는 중에 앱을 내려도 보낸 행의 `sent_at`이 남는다.
- gateway가 클라이언트가 보낸 `X-User-*`를 지우고, `/api/admin/**`을 `ADMIN`에게만 열고, `lb://` 라우트로 넘긴다.
- 전환 전후로 같은 부하를 주어 p95와 커넥션 대기 시간을 비교한다.

## 되돌리는 조건
- 같은 부하에서 p95가 눈에 띄게 나빠지고 그 원인이 풀 크기 · 설정이 아닐 때
- 스트리밍 응답(SSE · WebSocket)이 주된 기능이 될 때
