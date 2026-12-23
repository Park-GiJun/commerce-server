# commerce-server

모의 커머스 MSA. 상품 · 재고 · 장바구니 · 주문 · 결제 · 배송을 내 서비스가 소유하고, 주문은 Kafka 이벤트 사가로 흐른다. 학습 · 포트폴리오 프로젝트다. 실제 PG · 택배사에 요청을 보내지 않는다.

> **상태: M1(핵심 루프)을 만드는 중이다.** 골격이 있고 설계는 확정됐다. `catalog`(분류 · 상품 등록 · 공개 · 조회)와 `display`(행사 · 기획전 · 상품 사본)가 돌고, `user`는 가입 · 로그인을 만드는 중이며, 재고 · 장바구니 · 주문 · 결제 · 배송은 골격만 있다. 콘솔은 `https://sub.gijun.net`에 떠 있고 분류 · 상품 · 이벤트 · 기획전을 백엔드에서 읽는다 (나머지는 더미). 설계는 [F001](docs/design/F001-core-commerce-loop.md)(핵심 루프) · [F002](docs/design/F002-display-main.md)(전시), 진행 상황은 [M0](docs/plan/M0-bootstrap.md) · [M1](docs/plan/M1-core-loop.md) · [M4](docs/plan/M4-console.md) · [M5](docs/plan/M5-display.md)다.

## 구성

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
| `display-service` | 19624 | `commerce_display` | 전시(행사 · 기획전, 판매 집계, 순위, 맞춤상품). 행사 · 기획전이 돌고 판매 집계 · 순위 · 맞춤상품은 만드는 중이다 ([M5](docs/plan/M5-display.md)) |

## 주문 흐름

```
장바구니 → POST /api/orders ─ order.placed ─▶ inventory (재고 예약)
                                              │ reservation.reserved / rejected
        ◀──────────── order (AWAITING_PAYMENT / REJECTED) ◀┘
                      │ order.confirmed ─▶ payment (결제 대상) · cart (주문한 줄 가운데 접수 뒤 바뀌지 않은 것 비우기)
  POST /api/payments ─▶ payment (모의 PG) ─ payment.approved ─▶ order (PAID) ─ order.paid ─▶ inventory (확정) · shipping (배송)
                                                                 ◀─ shipment.shipped / delivered ─┘
결제 시한(30분) 만료 · 회원 취소 ─ order.cancelled ─▶ inventory (해제) · payment (결제 대상 닫기)
```

## 스택

Kotlin 2.4 · JDK 25 · Spring Boot 4.2(Spring MVC + 가상 스레드, gateway는 아직 WebFlux) · Spring Cloud(Gateway · Eureka · Config Server) · Exposed DSL(JDBC) · HikariCP · PostgreSQL · OpenFeign + Resilience4j · Kafka(`spring-kafka`) · Micrometer Tracing(OTel)

골격은 `trading-server`에서 승계했다 ([ADR-0001](docs/adr/0001-inherit-trading-server-skeleton.md)).

## 빌드 · 실행

```
./gradlew build
```

JDK 25가 필요하다 (`JAVA_HOME`).

### 로컬 개발 환경

docker만 있으면 된다. Postgres(DB 8개 + 롤 `commerce_app`) · Kafka(단일 브로커) · Garage(상품 이미지 저장소, [ADR-0013](docs/adr/0013-product-image-upload-object-storage.md))를 띄우고 마이그레이션(Flyway, [ADR-0007](docs/adr/0007-flyway-container-outside-apps.md)) · 토픽 생성 · 이미지 저장소 준비(버킷 · 키 · 시드 그림)까지 한 번에 한다.

```
./dev up       # 처음엔 .env.dev 를 .env.dev.example 에서 만든다. 여러 번 해도 안전하다
./dev down     # 내린다 (데이터는 남는다)
./dev reset    # 데이터까지 지우고 다시 up
./dev migrate  # 새 V*.sql 을 더했을 때
./dev topics   # CommerceTopics 를 고쳤을 때
./dev status   # 마이그레이션 · 토픽 상태
./dev psql <svc>
./dev storage  # 이미지 저장소의 버킷 · 키 · 시드 그림을 다시 맞춘다 (infra/storage/README.md)
./dev seed     # 로컬 dev 전용 보기 데이터(분류 38 · 상품 144)를 catalog DB 에 바로 넣는다. 이벤트를 내지 않는다 (infra/seed/dev/README.md)
./dev keys     # .env.dev 의 JWT 키 쌍이 비어 있으면 만들어 채운다 (up 도 부른다)
```

Postgres는 `127.0.0.1:25432`, Kafka는 `127.0.0.1:29092`, Garage는 S3 API `127.0.0.1:19640` · 웹 엔드포인트 `127.0.0.1:19641`이다. 앱은 IDE나 `bootRun`으로 띄우고 env는 `.env.dev`에서 넣는다 (`set -a; . ./.env.dev; set +a; ./gradlew :services:order-service:bootRun`). Windows는 Git Bash에서 실행한다.

로컬 Postgres는 홈서버와 같은 18로 맞춘다. 지금은 16이고, 올리는 일은 [M0/01](docs/plan/M0/01-skeleton.md) 단계 10이다.

띄우는 순서는 `config-server`(19604) · `discovery-server`(19602) → gateway · 서비스다.

| env | 누가 쓰나 | 내용 |
|---|---|---|
| `CONFIG_SERVER_URL` | gateway · 모든 서비스 | 예: `http://localhost:19604` |
| `EUREKA_URL` | gateway · 모든 서비스 | 예: `http://localhost:19602/eureka/` |
| `EUREKA_INSTANCE_HOSTNAME` | gateway · 모든 서비스 | Eureka 에 등록할 호스트 이름. 로컬은 `localhost` |
| `OTLP_TRACING_ENDPOINT` | gateway · 모든 서비스 | trace 수집 주소 |
| `KAFKA_BOOTSTRAP_SERVERS` | 모든 서비스 | Kafka 주소 |
| `DB_USERNAME` · `DB_PASSWORD` | 모든 서비스 | 앱 롤 `commerce_app` |
| `USER_DB` … `DISPLAY_DB` | 해당 서비스 | `host:port/database` (primary. 쓰기와 명령 안의 조회) |
| `USER_DB_READ` … `DISPLAY_DB_READ` | 해당 서비스 | `host:port/database` (읽기 replica. 조회 API). 없으면 `<SVC>_DB`와 같다 ([ADR-0010](docs/adr/0010-read-replica-for-query-api.md)) |
| `JWT_PRIVATE_KEY` | user-service | ES256 개인키 (PKCS#8, [ADR-0004](docs/adr/0004-jwt-es256-gateway-verification.md)) |
| `JWT_PUBLIC_KEY` | gateway | ES256 공개키 (X.509, [ADR-0004](docs/adr/0004-jwt-es256-gateway-verification.md)) |

값이 없거나 Config Server · DB에 붙지 못하면 부팅이 실패한다.

JWT 키 두 개는 PEM에서 `BEGIN` · `END` 줄을 뺀 base64 본문 한 줄로 넣는다. 따옴표도 `\n` 이스케이프도 넣지 않는다. 그래야 `./dev` · `set -a; . ./.env.dev` · IntelliJ EnvFile이 같은 값을 읽는다. 로컬 키 쌍은 `./dev keys`가 openssl(없으면 docker의 `alpine/openssl`)로 P-256 키를 만들어 `.env.dev`에 채운다. 이미 둘 다 있으면 건드리지 않고, 하나만 있으면 멈춘다. `.env.dev`는 커밋하지 않는다.

## 문서

| 문서 | 내용 |
|---|---|
| [docs/design/F001](docs/design/F001-core-commerce-loop.md) | 핵심 루프: 판매 규칙, 용어, 서비스 경계, 데이터, API, 이벤트 계약, 흐름, 불변식 |
| [docs/design/F002](docs/design/F002-display-main.md) | 전시(메인 화면): 행사 · 기획전, 판매 집계, 순위, 맞춤상품, 상품 사본 채우기 |
| [docs/adr](docs/adr/README.md) | 되돌리기 어려운 결정 |
| docs/plan: [M0](docs/plan/M0-bootstrap.md) · [M1](docs/plan/M1-core-loop.md) · [M4](docs/plan/M4-console.md) · [M5](docs/plan/M5-display.md) | 마일스톤과 단계. 진행 상황은 단계 파일에 있다 |
| [deploy/README.md](deploy/README.md) | 홈서버 배포 · 되돌리기 (ADR-0009), 홈서버에서 이미지 빌드 (ADR-0017) |
| [client/README.md](client/README.md) | 콘솔(프런트엔드). 독립 Gradle 빌드, 개발 서버 `19630` ([ADR-0011](docs/adr/0011-console-client-kmp-compose-html.md), 계획 [M4](docs/plan/M4-console.md)) |
| [infra/db/README.md](infra/db/README.md) | 마이그레이션 (ADR-0007) |
| [infra/seed/README.md](infra/seed/README.md) | 가게의 처음 데이터(분류 · 상품 · 재고, 전시의 기획전 · 배너 · 띠)와 넣는 스크립트 |
| [infra/storage/README.md](infra/storage/README.md) | 상품 이미지 저장소 (ADR-0013) |
