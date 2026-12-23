# CLAUDE.md

이 파일은 Claude Code(claude.ai/code)가 이 저장소에서 작업할 때 따르는 가이드다.

## 프로젝트 개요

**commerce-server: 모의 커머스 MSA.**
상품 · 재고 · 장바구니 · 주문 · 결제 · 배송을 내 서비스가 소유한다. 실제 PG · 택배사에 요청을 보내지 않는다(모의 PG). 학습 · 포트폴리오 프로젝트다.

**도메인 설계의 정본은 `docs/design/F001`이다.** 판매 규칙, 용어집, 서비스 경계, 데이터 소유, 이벤트 계약, 흐름, 정합성 불변식이 거기에 있다. 전시(메인 화면)의 정본은 `docs/design/F002`다.
서비스 여덟(`user` · `catalog` · `inventory` · `cart` · `order` · `payment` · `shipping` · `display`)의 경계는 F001 §4 · F002 §4와 ADR-0003 · ADR-0012가 정한다. 경계를 바꾸려면 문서를 먼저 고치고 모듈을 따라 바꾼다.

**설계의 정본은 `docs/`다.** 이 파일은 설계 요약이 아니라 **코드를 만질 때 지킬 규칙**만 담는다.
규칙과 문서가 어긋나면 임의로 고르지 말고 사용자에게 묻는다.

| 문서 | 내용 |
|---|---|
| `docs/design/` | 기능 설계 `F{번호}-{slug}.md`. F001은 핵심 루프(판매 규칙, 용어집, 경계, 데이터, API, 이벤트 계약, 흐름, 불변식), F002는 전시(행사 · 기획전 · 순위 · 맞춤상품) |
| `docs/adr/` | 되돌리기 어려운 결정 (스택, 경계, 데이터 소유, 메시지 계약). 결정이 나오면 여기에 먼저 적는다 |
| `docs/plan/` | 마일스톤(목표 · DoD · 단계)과 단계 파일. **진행 상황은 여기에만 적는다** |
| `docs/diagrams/` | 설계 그림의 원본(JSON)과 만드는 스크립트. 결과물은 콘솔의 `/design/`이다. 정본은 F001 · F002 · ADR이고 그림은 그것을 그린 것이다. 더하는 법은 `docs/diagrams/README.md` |

**골격 · 컨벤션은 저장소 `trading-server`(로컬 `C:\Users\ParkGijun\IdeaProjects\trading-server`)를 승계했다** (ADR-0001, 같은 헥사고날 구조의 MSA). 실행 모델과 서비스 간 조회 클라이언트는 갈라졌다 (ADR-0018 · ADR-0019).
이 파일에 없는 코드 규칙은 trading-server의 CLAUDE.md와 코드를 따르되, **도메인 지식(주식 거래)과 WebFlux · 코루틴 · R2DBC 방식은 가져오지 않는다.** 되돌리기 어려운 결정은 이 저장소 `docs/adr/`에 다시 적는다.

- Kotlin 2.4 / JDK 25 / Spring Boot 4.2 / Spring Cloud 2026.0 (Gateway · Eureka · Config Server, ADR-0002). 버전은 trading-server와 따로 올린다 (ADR-0001)
- 웹 계층: **Spring MVC**(Tomcat) + **가상 스레드**. 코드는 `suspend` · Reactor 없이 **동기 코드**로 쓴다 (ADR-0018)
- 영속성: **Exposed DSL(JDBC)** + HikariCP + PostgreSQL (DB-per-service)
- 서비스 간 조회: **OpenFeign** + **Resilience4j** 서킷 브레이커 (ADR-0019)
- 메시징: **`spring-kafka`** (Reactor Kafka 미사용) · 관측: **Micrometer Tracing(OTel)**
- 캐시/상태: 처음엔 쓰지 않는다. 필요가 측정으로 확인되면 Redis(Redisson)를 넣고 ADR에 적는다

> **동기 스택으로 바꾸기로 했고 코드는 아직 옮기지 않았다** (ADR-0018 · ADR-0019). 이 파일은 옮긴 뒤의 규칙을 적는다. 지금 코드는 WebFlux · 코루틴 · Exposed R2DBC · `@HttpExchange`이고 `<Svc>ArchitectureTest`도 포트와 WebAdapter에 `suspend`를 요구한다.
>
> - 옮기기 전에 기존 코드를 고칠 때는 그 코드의 방식(`suspend`, 리스너의 `runBlocking(MDCContext())` 경계)을 따른다. 한 모듈에 두 방식을 섞지 않는다.
> - `cart` · `order` · `payment` · `shipping`의 업무 코드는 옮긴 뒤에 쓴다. `libs/shared`와 서비스 여덟을 한 번에 옮기고, gateway는 그다음에 옮긴다.
> - 다 옮기면 이 문단을 지운다.

## 누가 무엇을 만드는가

**코드는 사용자가 쓴다. Claude는 설계 보조, 문서화, 리뷰, 커밋 히스토리를 맡는다.**

- Claude는 **요청받지 않은 프로덕션 코드를 쓰지 않는다.** 설계 질문에 답하고, 인터페이스 · 스키마 · 이벤트 계약 수준까지 제안하고, 요청받으면 리뷰한다. 설명에 필요한 짧은 스니펫은 괜찮다.
- 스캐폴드처럼 **명시적으로 맡긴 일**만 파일을 만든다.
- 커밋은 요청받을 때 한다. Claude는 커밋을 위해 코드를 고치지 않는다. 문제를 발견하면 커밋을 멈추고 리뷰 코멘트로 보고한다.
- 설계를 바꾸는 결정이 나오면 **코드보다 문서(ADR / design)를 먼저** 고친다.

## 가장 중요한 규칙 1: 상태 변경은 메시지로

> **다른 서비스의 상태를 바꾸는 일은 예외 없이 Kafka 메시지로 한다. 동기 HTTP는 조회에만 쓴다.**
>
> - 다른 서비스에 HTTP POST/PUT/PATCH/DELETE를 보내는 코드는 **리뷰에서 반려된다.**
> - 서비스 간 조회 클라이언트는 `@FeignClient`(이름은 Eureka의 `<svc>-service`)다. `url`을 적지 않고, `@GetMapping`만 선언하고, connect · read timeout을 클라이언트마다 명시한다. Resilience4j 서킷 브레이커로 감싸되 **fallback · Retry · TimeLimiter는 두지 않는다** (ADR-0019). 조회 경로는 `/internal/**`이고 gateway에 열지 않는다. 서비스 간 조회는 둘이다: `order → cart`(주문 접수, F001 §4)와 `display → catalog`(상품 사본 채우기, F002 §5.5).
> - **사용자 인증은 gateway 한 곳**에서 한다. JWT를 검증하고 `X-User-Id`를 넣는다. 서비스는 헤더의 신원만 믿고, 클라이언트가 보낸 `X-User-*`는 gateway가 지운다. 관리자 경로 `/api/admin/**`도 gateway가 막는다 (ADR-0004).

## 가장 중요한 규칙 2: 정합성 불변식

이 규칙이 깨지면 오류 없이 **재고나 돈이 생기거나 사라진다.** 정본은 F001 §9이고, 아래는 같은 번호의 요약이다. 어긋나면 F001이 맞다.

1. **재고 총량.** 상품마다 `available_quantity + reserved_quantity`는 입고(`RECEIVE`)로만 늘고 판매 확정(`COMMIT`)으로만 준다. 예약 · 해제는 둘 사이를 옮길 뿐이다.
2. **재고는 음수가 되지 않는다.** 조건부 UPDATE와 CHECK 제약으로 막는다. 못 바꾸면 거절이다.
3. **한 값의 소유자는 한 서비스다.** 재고는 `inventory`, 주문 상태 · 금액은 `order`, 결제 결과는 `payment`, 배송 상태는 `shipping`, 상품 · 분류는 `catalog`, 행사 · 기획전은 `display`만 바꾼다. 다른 서비스는 이벤트로 받아 사본만 가진다 (ADR-0003 · ADR-0012).
4. **재고를 잡지 않은 주문은 결제받지 않는다.** `order.order.confirmed`는 `inventory.reservation.reserved`를 받은 주문에만 나가고, `payment`는 `payable_order`가 `OPEN`일 때만 결제한다. 취소 · 만료와 겹친 승인은 M1의 알려진 예외다 (F001 §8.3).
5. **잡은 재고는 반드시 풀리거나 팔린다.** `reservation`은 `COMMITTED` 또는 `RELEASED`로 끝나고, 결제 대기 주문은 결제되거나 시한 + 유예 뒤 만료된다.
6. **금액은 계산으로만 정한다.** 줄 금액 = 단가 × 수량, 결제 금액 = 상품 금액 + 배송비. 승인된 결제 금액은 주문의 `total_amount`와 같고, 한 주문에 승인은 많아야 하나다.
7. **주문 가격은 고정이다.** 주문 줄의 단가는 접수 때 사본의 가격이고 그 뒤 바뀌지 않는다.
8. **상태는 전이로만 바뀐다.** `orders` · `reservation` · `payment` · `shipment` · 원장 행은 지우지 않는다. 바뀐 이유는 흔적 표(`stock_event` · `order_event` · `shipment_event`)에 남긴다.
9. **멱등 ID는 결정적이다.** `eventId`는 F001 §7의 규칙. 재처리 중복은 PK · UNIQUE와 `processed_event`가 흡수하고, 멱등 기록은 도메인 변경과 **같은 트랜잭션**이다.
10. **계산 함수는 순수 함수다**: 금액 · 배송비, 재고 예약 판정, 결제 시한 · 만료 판정, 모의 PG 판정. I/O · 시계 · 난수를 직접 부르지 않는다. "현재 시각"은 `Clock` 주입.
11. **장애 시 건너뛰지 않는다.** DB에 쓰지 못하면 그 레코드를 ack하지 않고 재시도한다. 지연은 허용하되 이벤트 누락은 허용하지 않는다.

## Kafka 규칙 (spring-kafka)

- 토픽 이름은 `commerce.<context>.<subject>.<event>.v<N>`, 컨슈머 그룹은 `commerce-<svc>-service`다 (공유 브로커, ADR-0008). 상수는 `libs/contracts`의 `CommerceTopics`에 둔다. 계약 없이 리스너부터 만들지 않는다.
- 메시지 key와 value는 `String`, value는 JSON envelope(`eventId`, `eventType`, `schemaVersion`, `occurredAt`, `producer`, `payload`)다. 호환 규칙: 필드 추가만 허용한다. 삭제 · 의미 변경은 `v{N+1}` 토픽.
- **직렬화 · acks · idempotence 설정은 Config Server의 공통 yml(`config-repo/application.yml`) 한 곳에만 둔다.** 서비스별 yml에는 group-id만 둔다.
- 파티션 키는 순서가 필요한 단위로 잡는다. 주문 흐름은 `orderId`, 상품은 `productId`. 토픽마다 F001 §7 표에 적는다.
- **`AckMode.MANUAL`**: 처리가 완전히 끝난 뒤에만 `acknowledge()`. auto-commit 금지.
- 리스너 `concurrency` ≤ 파티션 수. 리스너 안에서 레코드 처리를 **다른 스레드로 넘기고 끝내지(fire-and-forget) 않는다.**
- **리스너는 일반 함수이고, 레코드를 받은 스레드에서 끝까지 처리한다.** `runBlocking` 경계를 두지 않는다.
- 레코드 오류는 `DefaultErrorHandler`(지수 백오프) → `{topic}.DLT`. **인프라 장애는 DLT로 보내지 않는다.** 판별은 `KafkaRecordFailures.isInfrastructure` 한 곳이 하고, 예외 타입뿐 아니라 SQLState(`08` · `53` · `57P`)까지 본다 (ADR-0018). 앞 단계 이벤트가 아직 반영되지 않아 기다리는 경우도 DLT로 보내지 않고 재시도한다 (F001 §7 "토픽 사이의 순서").
- Producer는 `KafkaTemplate.send()`의 ack를 기다린 뒤 다음 단계로 간다.
- DB 변경과 함께 나가야 하는 메시지는 **outbox**에 같은 트랜잭션으로 적고 relay가 보낸다 (ADR-0005).

## 동기 스택에서 지키는 것

DB 접근은 **Exposed DSL 하나**로 한다. 리포지토리 인터페이스, 엔티티 클래스, `@Transactional`, `JdbcTemplate`은 쓰지 않는다.

- **표 정의는 `object <Agg>Table : Table("표이름")`** 로 쓰고 `infrastructure/adapter/outbound/persistence/<aggregate>/`에 둔다. `IdTable` · `Entity`(DAO)는 쓰지 않는다. `toModel(row)`과 `assign(statement, model)`을 같은 곳에 둔다.
- **트랜잭션은 application 핸들러가 `TransactionPort`로 연다.** 어댑터는 트랜잭션을 열지 않는다 (ADR-0010).
  - `write { }`: 명령. primary.
  - `read { }`: primary를 읽기 전용으로. 명령 처리 안의 조회(검증 · 잠금 · 차감 전 읽기), 쓰고 바로 읽기(생성 직후 응답 · 사가 단계 · outbox relay)는 여기다.
  - `query { }`: **QueryHandler의 조회 API만** 쓴다. 읽기 replica로 가고 수 ms~ 늦을 수 있다. CommandHandler · Kafka 리스너 · relay는 `query { }`를 부르지 않는다.
- **트랜잭션은 스레드에 묶인다.** `TransactionPort` 블록 안에서 다른 스레드로 일을 넘기지 않고, HTTP를 부르지 않는다. 막힌 HTTP가 커넥션을 붙잡으면 풀이 마른다.
- Exposed 트랜잭션 재시도는 **1회로 고정**한다.
- **DB 앞의 상한은 Hikari 풀이다** (primary 5 + replica 5). 가상 스레드는 동시 요청 수를 막지 않는다. `connection-timeout`을 명시한다.
- 기동 시 DB 메타데이터를 미리 읽는다. DB가 없으면 부팅이 실패하는 것이 정상이다.
- 서버 모듈에 `kotlinx-coroutines-*` · `reactor-*` · R2DBC를 직접 의존으로 넣지 않는다. 콘솔(`client/`)의 코루틴은 브라우저 코드라 이 규칙의 대상이 아니다.
- **서비스는 스키마를 올리지 않는다.** 마이그레이션은 `infra/db/<service>/V*.sql`이고 앱 바깥의 Flyway 컨테이너가 `infra/db/migrate.sh`로 `commerce_app` 롤로 적용한다 (ADR-0007). 로컬은 `./dev up`. 서비스의 JDBC 드라이버는 업무 쿼리에만 쓰고, 마이그레이션 라이브러리(Flyway · Liquibase)는 서비스에 넣지 않는다.
- 표 정의 · 쿼리는 **진짜 PostgreSQL로 테스트한다** (embedded-postgres). 표를 만들면 왕복 테스트 `<Agg>TableTest`를 쓴다.
- 제약 위반은 메시지를 파싱하지 않고 `ConstraintViolations.nameOf(e)`로 제약 이름을 꺼내 판별한다.
- enum은 `VARCHAR` + `enumerationByName`. PostgreSQL enum 타입은 쓰지 않는다.
- Jackson은 **3**(`tools.jackson.*`)이다.

## 도메인 값 규칙

- **값은 VO로 다룬다.** 식별자 · 금액 · 수량을 `String` · `Long` 그대로 넘기지 않는다. 여러 서비스가 쓰는 값은 `libs/contracts/vo`(F001 §3의 표), 한 서비스 안의 값은 `domain/<agg>/vo`에 `@JvmInline value class`로 두고 생성 때 검증한다. 새 값이 생기면 VO부터 만든다.
- 금액 `Money`는 `Long` 원(KRW), 수량 `Quantity`는 `Long` 개다. `Double`/`Float` 금지. 줄 금액은 `Money × Quantity`(안에서 `Math.multiplyExact`)로 계산한다.
- VO는 JSON · DB에서 감싼 값 그대로다. 표의 `toModel` / `assign`과 웹 DTO의 `from()` / `toCommand()`가 감싸고 푼다.
- **시각은 UTC `Instant`.** 도메인이 "현재 시각"이 필요하면 `Clock`을 주입받는다. `Instant.now()`를 도메인에서 직접 부르지 않는다.
- **감사 컬럼(`created_at` · `created_by` · `updated_at` · `updated_by`)은 사람이 직접 만들고 고치는 표에만 둔다** (`category` · `product` · `app_user` · `cart_line` · `promotion` · `exhibition`, ADR-0016 · F001 §5). 이벤트로 바뀌는 표 · 넣기만 하는 표 · 사가 표에는 두지 않는다. 값은 앱이 싣는다: WebAdapter가 `X-User-Id`를 커맨드의 `actorId`(`UserId`)로 넘기고 핸들러가 `Clock` 시각과 함께 적는다. DB 기본값 · 트리거 · 자동 채움을 쓰지 않는다. 행을 고치는 명령은 `updated_*`를 함께 바꾼다.
- 카드 번호 전체를 저장 · 로그하지 않는다. 끝 네 자리만 남긴다.
- **이름을 새로 지을 때는 먼저 F001의 용어집을 본다.** 용어집에 없으면 먼저 추가한다.

## 공유 모듈 세 개: `kernel` · `shared` · `contracts`를 섞지 않는다

> ADR-0015가 네 번째 공유 모듈 `libs/api`(서버와 콘솔이 함께 쓰는 공개 API 계약의 소스)를 두기로 했다. 모듈은 아직 없다. 옮기는 순서와 진행은 `docs/plan/M4/11-shared-api-contract.md`이고, 모듈이 생기는 단계에서 이 절과 값 타입 · 에러코드 · DTO 매핑 규칙을 고친다. 그때까지는 아래 규칙대로다.

| 모듈 | 담는 것 | 담지 않는 것 |
|---|---|---|
| `libs/kernel` | **순수 Kotlin**: sealed `DomainException` 카테고리와 `ErrorCode`. domain 패키지가 의존해도 되는 유일한 공유 모듈(contracts 제외) | 어떤 라이브러리 의존도 (Spring · Exposed · Kafka · Jackson 금지) |
| `libs/shared` | 기술 공통: `TransactionPort`, Exposed 헬퍼, `ConstraintViolations`, `GlobalExceptionHandler`, outbox relay, 멱등 소비, 공통 Kafka 기반, testFixtures `TestDatabase` · `ServiceArchitectureSpec` | 도메인 지식 일체. domain 패키지는 shared에 의존하지 않는다 |
| `libs/contracts` | 서비스 간 **약속**: `CommerceTopics`, envelope, 페이로드, `EventIds`, 여러 서비스가 같은 뜻으로 쓰는 값(`UserId`, `ProductId`, `OrderId`, `Money`, `Quantity` …), JSON 매퍼 설정 | Spring · JDBC · Kafka 의존성, 한 서비스 안에서만 쓰는 값 |

무언가를 넣고 싶어지면 **"두 서비스 사이의 약속인가, 한 서비스의 사정인가"** 를 먼저 따진다. `libs/shared`에는 **세 번째로 필요할 때** 올린다. 두 번째까지는 그 서비스 안에 복사해 둔다.

### 예외: HTTP status는 카테고리가 정한다

- 서비스 예외는 `libs/kernel`의 sealed `DomainException` 카테고리(`Validation` 400, `Unauthorized` 401, `Forbidden` 403, `NotFound` 404, `Conflict` 409, `Unprocessable` 422, `Unavailable` 503 …) 중 하나를 상속한다. `RuntimeException`을 직접 상속하지 않는다.
- 에러코드 enum은 서비스마다 하나씩(`UserErrorCode`, `CatalogErrorCode`, `InventoryErrorCode`, `CartErrorCode`, `OrderErrorCode`, `PaymentErrorCode`, `ShippingErrorCode`, `DisplayErrorCode`) 두고, enum에 HTTP status를 넣지 않는다.

### 예외: 번역은 경계에서, 방향마다 한 곳

원시 예외(`IllegalArgumentException`, 제약 위반, 읽기 실패)에 뜻을 붙이는 일은 그 예외가 들어오는 경계의 어댑터가 한다. `DomainException`을 HTTP 응답으로 바꾸는 곳은 `GlobalExceptionHandler` 하나다.

| 원시 예외 | 번역하는 곳 | 결과 |
|---|---|---|
| 요청 값의 `require` 실패 (값 타입 · 커맨드 · 조회 입력) | 인바운드 WebAdapter(DTO의 `toCommand()` / `toQuery()`)의 `requestValue { }` | `InvalidRequestException`(400 `INVALID_REQUEST`) |
| 레코드를 읽지 못함 · 계약과 다른 값 | Kafka 리스너 | `ContractViolationException` → DLT |
| DB 제약 위반 (UNIQUE · CHECK) | 아웃바운드 persistence 어댑터. `ConstraintViolations.nameOf(e)`로 제약 이름을 본다 | 그 서비스의 `DomainException`, 또는 포트의 반환값(`Boolean` · `null`) |
| 서비스 간 조회 실패 (서킷 열림 · 연결 실패 · timeout · 5xx) | 아웃바운드 client 어댑터. `NoFallbackAvailableException`이면 `cause`를 본다 | `Unavailable` 503. 4xx는 우리 요청이 틀린 것이라 번역하지 않는다 (ADR-0019) |
| 그 밖 전부 | 번역하지 않는다 | 웹은 500, 리스너는 재시도 뒤 DLT |

- **application은 `try` / `catch`를 쓰지 않는다** (`<Svc>ArchitectureTest`가 본다). 핸들러는 포트가 돌려준 값(`null` · `false`)을 보고 `DomainException`을 던지기만 한다. 제약 위반의 판별을 핸들러에 두지 않는다.
- domain은 `require` · `check`와 `DomainException`만 던진다. 다른 예외를 `DomainException`으로 바꾸는 `catch`를 두지 않는다. 순수 함수가 바깥 문자열을 풀다가 난 예외를 `IllegalArgumentException`으로 맞추는 것(커서 코덱)은 된다.
- `GlobalExceptionHandler`가 `IllegalArgumentException`을 400으로 바꾸게 하지 않는다. `requestValue` 밖에서 난 것은 우리 코드나 저장된 값이 틀린 것이고 500이 맞다.
- 값 타입은 `ValidationException`을 던지지 않는다. 에러코드를 모른다.
- 새 WebAdapter는 틀린 값마다 400이 나오는지 테스트로 본다. `requestValue`로 감싸지 않으면 500이 되고, 이것은 컴파일도 아키텍처 테스트도 잡지 못한다.

## 모노레포 구조

```
commerce-server/
├─ build-logic/               convention plugins (commerce.kotlin · commerce.spring-service · commerce.testing)
├─ gradle/libs.versions.toml  버전은 여기 한 곳에서만 관리
├─ platform/                  api-gateway(진입점, JWT 검증) · discovery-server(Eureka) · config-server(설정, `config-repo/`)
├─ services/<svc>             Gradle 모듈 하나 (domain은 패키지)
├─ libs/                      kernel · shared · contracts
├─ infra/                     init-databases.sql · db/<svc>/V*.sql · db/migrate.sh(Flyway, ADR-0007) · kafka/create-topics.sh · kafka/topics.txt(생성) · storage/init.sh(상품 이미지 저장소의 버킷 · 키, ADR-0013) · seed/catalog.json · seed/seed.sh(가게의 처음 데이터) · seed/images.sh(시드 그림 올리기) · dev/compose.yml(로컬)
├─ client/                    콘솔(프런트엔드). 루트 빌드와 따로 도는 독립 Gradle 빌드: contract · core · demo · web (KMP JS + Compose HTML, ADR-0011, `client/README.md`)
├─ deploy/                    홈서버 배포: deploy.sh(빌드 · up) · docker-compose.yml · nginx/ (ADR-0009 · ADR-0017). 루트 Dockerfile(다단계, jar도 여기서 빌드) · Jenkinsfile
├─ dev                        로컬 개발 인프라 진입점 (`./dev up` · `down` · `reset`). env 예시는 `.env.dev.example`
└─ docs/                      설계 정본
```

### 모듈과 포트 (대역 196xx)

| 모듈 | 포트 | DB | 역할 |
|---|---|---|---|
| `api-gateway` | 19600 | - | 진입점. JWT 검증, `X-User-*` 헤더 주입, 관리자 경로 차단, `lb://` 라우팅 |
| `discovery-server` | 19602 | - | Eureka 서버 |
| `config-server` | 19604 | - | Config Server(native). 설정 저장소는 이 모듈의 `config-repo/` |
| `user-service` | 19610 | `commerce_user` | 회원, 로그인, 토큰 발급 |
| `catalog-service` | 19612 | `commerce_catalog` | 분류, 상품 등록 · 공개 |
| `inventory-service` | 19614 | `commerce_inventory` | 재고, 입고, 주문별 재고 예약 · 확정 · 해제 |
| `cart-service` | 19616 | `commerce_cart` | 장바구니 |
| `order-service` | 19618 | `commerce_order` | 주문 접수 · 금액 계산 · 상태, 결제 시한 · 만료 |
| `payment-service` | 19620 | `commerce_payment` | 결제 요청, 모의 PG 승인 · 거절 |
| `shipping-service` | 19622 | `commerce_shipping` | 배송 생성 · 출고 · 배송 완료 |
| `display-service` | 19624 | `commerce_display` | 전시(행사 · 기획전, 판매 집계, 순위, 맞춤상품) |

- 패키지 루트는 `com.gijun.commerce.<svc>`다 (`apigateway`, `discoveryserver`, `configserver`, `user`, `catalog`, `inventory`, `cart`, `order`, `payment`, `shipping`, `display`).
- 격리: DB `commerce_*`, Redis `commerce:`(쓰게 되면), 토픽 `commerce.`, 컨슈머 그룹 `commerce-<svc>-service`, 컨테이너 · 이미지 `commerce-` (ADR-0008 · ADR-0009).
- 로컬 dev 인프라: Postgres `127.0.0.1:25432`, Kafka `127.0.0.1:29092` (trading-server의 15432 · 19092와 겹치지 않는다), Garage S3 API `127.0.0.1:19640` · 웹 엔드포인트 `127.0.0.1:19641`.

## 서비스 내부 구조 (헥사고날 + CQRS)

의존 방향은 항상 **바깥 → 안쪽**이다. domain과 application은 infrastructure를 모른다. 방향은 **Konsist 테스트(`<Svc>ArchitectureTest`)로 강제한다.**

```
services/<svc>/   com.gijun.commerce.<svc>/
├─ domain/                 <aggregate>/{model, vo, enums, service, exception}   ← 순수 Kotlin (stdlib · kernel · contracts만)
├─ shared/                 domain/exception/<Svc>ErrorCode.kt · infrastructure/config · web/common
├─ application/            레이어 우선 · 평면
│   ├─ dto/command · dto/query · dto/result · dto/condition
│   ├─ handler/<Agg>CommandHandler.kt · <Agg>QueryHandler.kt
│   ├─ port/inbound/<Agg>CommandUseCases.kt · <Agg>QueryUseCases.kt
│   └─ port/outbound/{persistence, message, cache, client, storage, security}/
└─ infrastructure/adapter/
    ├─ inbound/web/<aggregate>/<Agg>[Admin|Internal]{Command|Query}WebAdapter.kt + dto/
    ├─ inbound/message/         Kafka 리스너
    ├─ inbound/job/             기동 때 · 주기로 도는 작업 (예: display의 사본 채우기 `ProductCopyBackfillRunner`)
    └─ outbound/{persistence/<aggregate>/(<Agg>Table · <Agg>PersistencePortAdapters), message, cache, client, storage, security}
```

- 패키지 경로는 전부 소문자 한 단어(복합어는 붙여 쓴다). 애그리거트 디렉터리는 단수. 방향 패키지는 **`inbound` / `outbound`**.
- **REST 진입점은 `<이름>WebAdapter`** 다. HTTP를 벗겨 커맨드로 바꾸는 일만 하고 판단은 하지 않는다. Kafka 리스너도 같다.
- WebAdapter는 노출 대상(public · admin · internal)과 command/query로 나눈다. 이름은 `<Agg>[Admin|Internal]{Command|Query}WebAdapter`이고 public은 접두어가 없다 (`ProductQueryWebAdapter`, `ProductAdminCommandWebAdapter`, `CartInternalQueryWebAdapter`). 노출 대상은 패키지가 아니라 이름에 넣는다. 패키지는 `inbound/web/<aggregate>/` 하나다.
- `Admin` 어댑터의 경로는 `/api/admin`으로, `Internal` 어댑터의 경로는 `/internal`로 시작하고, 그 밖의 어댑터는 둘 다로 시작하지 않는다. internal은 조회만 있으므로(규칙 1) `*InternalCommandWebAdapter`는 없다.
- `*CommandWebAdapter`는 command UseCase만, `*QueryWebAdapter`는 query UseCase만 의존한다. 이름과 경로, internal command 금지, command/query 의존 분리는 `<Svc>ArchitectureTest`로 강제한다.
- **인바운드 포트는 1 UseCase = 1 메서드.** 한 핸들러가 command UseCase와 query UseCase를 함께 구현하지 않는다.
- 아웃바운드 포트의 인프라 접미사는 고정: DB `Persistence`, Kafka `Message`, Redis `Cache`, HTTP `Client`, 오브젝트 저장소 `Storage`(ADR-0013), 해시 · 서명 `Security`(ADR-0004).
- `dto/condition`은 아웃바운드 persistence 포트가 받는 조회 조건(`<Agg>Conditions.kt`)이다. 인바운드 UseCase의 입력인 `dto/query`와 섞지 않는다.
- 응답 DTO는 도메인 모델을 그대로 직렬화하지 않는다. 매핑은 DTO companion의 `from()`, 요청 쪽은 `toCommand()` / `toQuery()`.
- **포트, 핸들러, WebAdapter는 전부 일반 `fun`** 이다. 운영 코드에 `suspend` · `kotlinx.coroutines` · `reactor` · `io.r2dbc`를 쓰지 않는다. `<Svc>ArchitectureTest`로 강제한다.
- **Feign은 `infrastructure/adapter/outbound/client` 밖으로 나가지 않는다.** application은 `<이름>ClientPort`만 안다. 받는 쪽 WebAdapter와 인터페이스를 공유하지 않는다 (ADR-0019).
- application에서 Spring 어노테이션은 **핸들러의 `@Service` 하나만** 허용한다.
- 도메인 모델은 **`<Name>Model`** 접미사. 계약 페이로드는 `<Event>V<N>`.
- 포매팅은 ktlint(`ktlint_official`). `./gradlew spotlessApply`.
- **테스트 이름은 한국어다.** 스펙(Kotest `FunSpec`) 클래스에 `@DisplayName("…")`으로 그 스펙이 보는 것의 짧은 명사구를 붙이고(용어는 F001, 예: `CategoryCommandHandlerTest` → "분류 명령 핸들러"), 테스트는 `test("~면 ~다")` 꼴의 문장으로 쓴다. 테스트 출력(테스트별 결과, 실패의 원인 · 스택 · 표준 출력, 모듈별 요약)은 `commerce.testing`이 정한다.
- **테스트는 Kotest · mockk 같은 코틀린 테스트 도구를 적극적으로 쓴다.** 서버는 Kotest `FunSpec`과 kotest 단언(`shouldBe` · `shouldThrow` …), 계산은 `kotest-property`. 경계 밖의 협력 객체(다른 서비스의 클라이언트 · 메시지 · 저장소 포트)의 대역은 mockk 또는 손으로 쓴 가짜다. 도메인 모델 · VO · 표 · 트랜잭션은 mock하지 않고, 표 · 쿼리 · 핸들러는 진짜 PostgreSQL로 본다. 콘솔은 `client/README.md`.
- **테스트는 영향받는 부분만 돌린다.** 검증할 때 루트 `./gradlew build` · 전체 테스트를 매번 돌리지 않는다. 한 서비스가 바뀌었으면 `:services:<svc>-service:test`(더 좁으면 `--tests`), `libs/**` · `build-logic/**` · `gradle/**`처럼 여러 모듈이 의존하는 것이 바뀌었으면 의존하는 모듈까지, 콘솔은 `client/`의 바뀐 모듈만, 문서만 바뀌었으면 돌리지 않는다. 무엇을 돌렸고 무엇을 돌리지 않았는지 보고에 적는다.
- **소스(`*.kt`, `*.kts`)에 주석을 쓰지 않는다.** KDoc · `TODO` 포함. 근거는 `docs/`에 적는다.

## 인증 (gateway)

- **JWT 검증은 gateway 한 곳**에서 한다. 신원은 `X-User-Id` 헤더로 서비스에 넘긴다. 클라이언트가 보낸 `X-User-*`는 항상 지운다.
- 서비스는 토큰을 검증하지 않고 헤더의 신원만 믿는다.
- 토큰은 `user-service`가 ES256으로 서명하고 gateway가 공개키(env `JWT_PUBLIC_KEY`)로 검증한다. 역할은 `scope` 클레임이고 `/api/admin/**`은 `SCOPE_ADMIN`만 통과한다 (ADR-0004).

## 인프라

- 로컬: `./dev up`이 Postgres(DB 8개 + 롤 `commerce_app`) · Kafka · Garage를 띄우고 마이그레이션 · 토픽 생성 · 이미지 저장소 준비(버킷 · 키 · 시드 그림)까지 한다.
- **상품 이미지는 S3 호환 오브젝트 저장소 Garage의 버킷 `commerce-images`에 둔다** (ADR-0013, `infra/storage/README.md`). 쓰는 것은 `catalog`뿐이고, 읽기(`/images/**`)는 서비스를 거치지 않고 리버스 프록시가 저장소로 넘긴다. 운영의 Garage는 홈서버 공용 인프라(`infra-garage`, homeserver-infra 저장소)다.
- Postgres에는 `postgres` 롤이 없다고 가정한다. DB · 롤 생성은 admin superuser로 하고, **앱은 전용 롤 `commerce_app`으로만 접속한다.**
- **Kafka 토픽은 `infra/kafka/create-topics.sh`로 명시적으로 만든다.** 정본은 `CommerceTopics.PARTITIONS`이고 스크립트는 거기서 만든 `infra/kafka/topics.txt`(DLT 포함)를 읽는다. `CommerceTopics`를 고치면 `./gradlew :libs:contracts:generateTopics`로 다시 만들고, 어긋나면 `TopicsFileTest`가 빌드를 실패시킨다. **파티션 수는 나중에 늘리지 않는다.** RF는 1.
- 로그는 stdout JSON, trace는 Micrometer Tracing(OTel bridge) → OTLP(env `OTLP_TRACING_ENDPOINT`), 지표는 `/actuator/prometheus`. 관측이 죽어도 주문은 멈추지 않는다.
- 호스트 IP · 계정명 · 시크릿 · API 키를 저장소에 커밋하지 않는다 (`.env.dev`는 미추적). 시크릿과 접속 정보(주소 · 계정 · 키)에는 fallback 기본값을 두지 않는다. 값이 없으면 부팅 실패가 정상이다. 저장소가 정한 값(포트 · 컨슈머 그룹)의 기본값과 `read-url`의 primary 대체(ADR-0010)는 예외다.
- **DB URL 환경변수는 서비스별로 따로 둔다** (`USER_DB`, `CATALOG_DB`, `INVENTORY_DB`, `CART_DB`, `ORDER_DB`, `PAYMENT_DB`, `SHIPPING_DB`, `DISPLAY_DB`).
- **기동 순서**: `config-server` · `discovery-server` → gateway · 서비스.
- 서버 앱은 전부 서블릿(Spring MVC) 앱이다. gateway는 `gateway-server-webmvc`다 (ADR-0018).
- 시크릿은 `config-repo/`에 두지 않는다. 값은 `${ENV}` 자리표시자로 적는다.
- **배포는 홈서버 compose 프로젝트 `commerce`다** (ADR-0009, `deploy/README.md`). Jenkins 잡 `commerce-server`와 수동 배포가 모두 `deploy/deploy.sh`를 쓴다. **jar와 이미지는 홈서버에서 `docker compose build`로 하나씩 빌드하고 `up -d`로 띄운다** (ADR-0017). 레지스트리에 push하지 않고 원격 빌더를 쓰지 않는다. 이미지 이름은 `commerce-<module>`이고 루트 `VERSION` · 커밋은 라벨로 남긴다. 되돌리기는 예전 커밋의 내용을 다시 빌드한다. Dockerfile은 BuildKit 전용이다. 공개 주소는 `sub.gijun.net` → 콘솔 컨테이너(`commerce-console`, `127.0.0.1:19601`)이고, 콘솔의 nginx가 `/api/**`를 gateway로, `/images/**`를 이미지 저장소로 넘긴다.
- **루트 `VERSION`이 정본이다.** `.githooks/pre-commit`이 커밋마다 끝자리를 1 올린다. 직접 고치지 않는다. 큰 자리는 `VERSION_BUMP=minor|major git commit ...`. 새로 클론하면 `git config core.hooksPath .githooks`.

## 리뷰 체크리스트 (Claude가 리뷰할 때)

1. 다른 서비스에 쓰기 HTTP 호출이 있는가 → 반려
2. 정합성 불변식을 위반하는가 (한 값을 두 서비스가 고치는가, 상태를 전이 없이 바꾸는가, 재고를 조건 없이 바꾸는가)
3. Kafka 소비자가 멱등인가, 멱등 기록이 도메인 변경과 같은 트랜잭션인가
4. `@Transactional`, `JdbcTemplate`, 마이그레이션 라이브러리, Reactor Kafka가 들어왔는가, 동기 코드에 `suspend` · 코루틴 · WebFlux · R2DBC가 섞였는가
5. domain 패키지가 Spring/Exposed/Kafka/Jackson · `libs/shared` · 같은 앱의 `application`/`infrastructure`/`shared`(`shared/domain/exception` 제외)를 import하는가, 금액 · 수량에 부동소수점을 쓰는가, `Instant.now()`를 직접 부르는가
6. `contracts`에 한 서비스 사정이 들어갔는가, `shared`에 도메인 지식이 들어갔는가
7. 이벤트 계약에서 필드 삭제 · 의미 변경이 있는가 (→ 새 버전 토픽)
8. 서비스가 JWT를 직접 검증하는가, 카드 번호 전체를 저장 · 로그하는가
9. 시크릿, API 키가 들어갔는가
10. `query { }`(replica)를 명령 처리 · 리스너 · "쓰고 바로 읽기"에서 부르는가, 조회 API가 `query { }` 대신 `write { }`로 primary를 잡는가
11. WebAdapter 이름의 노출 대상(`Admin` · `Internal`)과 command/query가 경로 · 의존하는 UseCase와 맞는가
12. application에 `try` / `catch`가 있는가, 제약 위반을 persistence 어댑터 밖에서 판별하는가, 요청 값을 `requestValue` 없이 값 타입 · 커맨드로 만드는가
13. `@FeignClient`가 `outbound/client` 밖에 있거나 `@GetMapping` 말고 다른 매핑을 선언하는가, timeout이 빠졌는가, fallback · Retry를 두는가, `TransactionPort` 블록 안에서 HTTP를 부르는가

## 문서 규칙

- 되돌리기 어려운 결정(스택, 경계, 데이터 소유권, 메시지 계약)은 `docs/adr/`에 ADR로 남긴다. 상태는 `Proposed → Accepted → Superseded/Deprecated`.
- 기능 설계는 `docs/design/F{번호}-{slug}.md`, 마일스톤 계획은 `docs/plan/M<n>-<slug>.md`와 단계 파일 `docs/plan/M<n>/<NN>-<slug>.md`에 둔다.
- **설계 문서(design · ADR 본문)는 완성형으로 둔다.** "(날짜) 추가함" 같은 진행 메모를 넣지 않는다. 진행 상황은 단계 파일에만 적는다.
