# ADR-0010. 조회 API는 읽기 replica에서 읽고, 명령과 명령 안의 조회는 primary에서 한다

- 상태: Accepted · 2026-12-06
- 관련: [F001 §6 · §9](../design/F001-core-commerce-loop.md), [ADR-0003](0003-order-saga-and-data-ownership.md), [ADR-0005](0005-outbox-relay.md), [ADR-0009](0009-homeserver-deploy-registry-images.md), `CLAUDE.md` "리액티브 스택에서 지키는 것"

## 맥락
- 홈서버 공유 Postgres에 스트리밍 복제 replica가 생겼다. primary는 `infra-net`의 `postgres-primary`(= `infra-postgres`):5432, replica는 `postgres-replica`:5432이고 PostgreSQL 18, **비동기** hot standby다. 평소 지연은 수십 ms다.
- 물리 복제라 롤 · 비밀번호 · database 이름이 primary와 같다. replica에 쓰면 `cannot execute … in a read-only transaction`으로 거부된다.
- replica는 `hot_standby_feedback=on`, `max_standby_streaming_delay=30s`다. replica에서 오래 도는 조회는 primary의 vacuum을 붙잡거나 복제 적용과 부딪혀 취소된다.
- primary의 `max_connections`는 100이고 commerce 말고 다른 앱도 쓴다. 지금까지 서비스 7개가 풀 10씩, 최대 70을 잡을 수 있었다.
- 서비스는 CQRS로 핸들러를 command / query로 나눈다. 트랜잭션은 핸들러가 `TransactionPort`로 연다.

## 결정

### 어떤 조회가 어디로 가나
| 블록 | 연결 | 쓰는 곳 |
|---|---|---|
| `write { }` | primary, 읽기 · 쓰기 | 명령 (상태 변경, outbox 기록, `processed_event` 기록) |
| `read { }` | primary, 읽기 전용 트랜잭션 | **명령 처리 안의 조회**(검증 · 중복 확인 · 차감 전 읽기), **쓰고 바로 읽기**(생성 직후 응답, 사가 단계의 다음 판단, outbox relay의 미전송 행 읽기), 서비스 내부 조회 `/internal/**` |
| `query { }` | replica(없으면 primary), 읽기 전용 | **QueryHandler가 처리하는 조회 API** (목록 · 검색 · 상세) |

- 기준은 "이 읽기가 방금 쓴 것을 봐야 하는가, 이 읽기로 무엇을 바꾸는가"다. 둘 중 하나라도 그렇다면 primary다. 사람에게 보여 주고 끝나는 조회만 replica다.
- outbox relay가 replica를 읽으면 `sent_at`을 적은 행이 아직 미전송으로 보여 같은 행을 다시 보낸다. 그래서 relay는 `read { }`다 (ADR-0005).
- 서비스 내부 조회(`order → cart`)는 주문 접수라는 명령 안의 조회이므로 primary다.
- CommandHandler · Kafka 리스너 · relay는 `query { }`를 부르지 않는다. `CLAUDE.md` 리뷰 체크리스트 10이 이것을 본다.

### 조회 엔드포인트별 연결
F001 §6의 `GET`은 아래 블록으로 읽는다. "방금 바꾼 것을 곧바로 다시 보는 화면"이어도 그 변경이 원래 비동기(이벤트로 반영)이거나 쓰기 응답이 이미 최신 값을 돌려주면 replica 지연(수십 ms)은 화면에 보이는 차이를 만들지 않으므로 `query { }`다. 쓰기 응답이 화면에 필요한 값을 돌려주지 않고 바로 뒤의 `GET`이 그 값을 보여 주는 화면만 primary에서 읽는다.

| 엔드포인트 | 블록 | 이유 |
|---|---|---|
| `GET /api/users/me` | `query { }` | 가입 응답이 `userId`를 준다. 회원 정보는 가입 뒤 M1에서 바뀌지 않는다 |
| `GET /api/products?categoryId=` · `GET /api/products/{productId}` | `query { }` | 공개 목록. 공개는 관리자가 하고 회원은 나중에 본다. 다른 서비스의 사본도 이벤트로 늦게 따라온다 |
| `GET /api/categories` | `query { }` | 공개 분류 나무. 위와 같다 |
| `GET /api/admin/categories` | `query { }` | 생성 응답이 `categoryId`를 주므로 하위 분류 생성은 그 값을 쓴다. 생성 · 이름 변경의 검증(중복 · 활성 · 깊이)은 명령 안의 조회라 `read { }`다 |
| `GET /api/admin/products?status=&size=&cursor=` | `query { }` | 관리자의 상품 목록. 등록 · 공개 응답이 그 상품의 값을 주므로 화면은 응답으로 행을 바꾼다 |
| `GET /api/admin/inventory/{productId}` · `GET /api/admin/inventory?productIds=` | `query { }` | 입고 응답이 수량을 준다. 예약 · 확정은 이벤트로 일어나 원래 늦게 보인다 |
| `GET /api/carts/me` | **`read { }`** | 담기(`PUT`) · 빼기(`DELETE`) 응답이 장바구니를 돌려주지 않고, 회원은 바로 장바구니 화면을 연다. 방금 담은 줄이 빠져 보이면 다시 담아 수량이 틀어진다. 회원 한 명의 행 몇 개라 primary 부담이 작다 |
| `GET /api/orders?status=&cursor=` · `GET /api/orders/{orderId}` | `query { }` | 상태(`AWAITING_PAYMENT` · `PAID` · `SHIPPED` …)는 이벤트로 바뀌어 클라이언트가 원래 다시 조회한다. 접수 직후 404는 F001 §6의 계약대로 다시 조회한다 |
| `GET /api/payments?orderId=` | `query { }` | 결제 응답이 `APPROVED` · `DECLINED`를 primary 값으로 준다. 결제 직후 주문 상세의 `PAID`는 이벤트 뒤라 replica 지연과 상관없이 늦다 |
| `GET /api/shipments?orderId=` | `query { }` | 배송 생성 · 출고 · 완료가 모두 이벤트나 관리자 명령 뒤에 일어난다 |
| `GET /api/admin/shipments?status=&size=&cursor=` | `query { }` | 관리자의 배송 목록. 배송은 이벤트로 생겨 원래 늦게 보이고, 출고 · 배송 완료 응답이 그 배송의 상태를 준다 |
| `GET /internal/carts/{userId}` | `read { }` | 주문 접수라는 명령 안의 조회다 |
| `GET /internal/products?size=&cursor=` | `read { }` | `display`의 사본 채우기가 읽는다 (F002 §5.5). 읽은 값이 다른 서비스의 사본이 된다 |

- `GET /api/carts/me`는 QueryHandler가 처리하지만 `read { }`를 연다. 담기 · 빼기 응답에 장바구니를 담도록 계약을 바꾸면 `query { }`로 옮긴다.

### API 계약
- 조회 API는 최신 쓰기보다 늦을 수 있다. 이 계약은 F001 §6 "조회의 지연"에 있다. 쓰기 응답은 primary에서 만든 값이므로 클라이언트는 그 값을 쓴다.

### 연결
- 서비스마다 연결 둘: `commerce.db.url`(primary)과 `commerce.db.read-url`(replica). config-repo는 `read-url`을 `<SVC>_DB_READ`, 없으면 `<SVC>_DB`로 만든다. compose도 `<SVC>_DB_READ`가 비면 `<SVC>_DB`를 넘긴다.
- `read-url`이 없거나 `url`과 같으면 풀을 따로 만들지 않고 `query { }`도 primary를 읽기 전용 트랜잭션으로 읽는다. 로컬 · 테스트는 이렇게 하나로 돈다.
- replica 풀은 세션 옵션 `default_transaction_read_only=on`으로 연다. 트랜잭션 표시를 잘못 해도 replica 쪽에서 쓰기가 섞이면 곧바로 실패한다.
- **replica에는 읽기 · 쓰기 트랜잭션을 한 번도 열지 않는다.** hot standby는 `BEGIN READ WRITE`(`SET TRANSACTION READ WRITE`) 자체를 `cannot set transaction read-write mode during recovery`로 거부한다. 기동 때 메타데이터를 미리 읽는 트랜잭션도 replica에서는 읽기 전용으로 연다. 일반 PostgreSQL에 `default_transaction_read_only=on`을 건 것으로는 이 차이가 드러나지 않으므로, 테스트는 `pg_basebackup -R`로 만든 진짜 standby(`postgres:18`, Testcontainers)에 붙여 본다 (`HotStandbyReplicaTest`, Docker가 없으면 건너뛴다).
- replica 문장에는 `statement_timeout`을 건다 (`commerce.db.read-statement-timeout`, 10s, 초 단위). Exposed는 문장마다 트랜잭션의 `queryTimeout`으로 `SET STATEMENT_TIMEOUT`을 보내므로 연결 옵션이 아니라 replica `R2dbcDatabase`의 `defaultQueryTimeout`으로 건다. primary는 0(제한 없음) 그대로다.
- 풀 크기는 `pool-size` 5 · `read-pool-size` 5 (`config-repo/application.yml`). primary는 8 × 5 = 40으로 줄고, replica에 40이 생긴다.
- 풀 지표는 primary `name=commerce`, replica `name=commerce-read`다.

## 대안
- **`read { }`를 replica로 바꾸고 primary 읽기용 블록을 새로 만든다**: 이름은 자연스럽지만 기본값이 "늦을 수 있는 읽기"가 된다. 실수하면 오류 없이 오래된 값으로 판단한다. 새 블록 `query { }`를 replica로 두면 실수의 기본값이 primary(느리지만 맞다)다.
- **트랜잭션 표시(readOnly)로 자동 라우팅**: 명령 안의 읽기 전용 조회까지 replica로 간다. 원칙과 맞지 않는다.
- **pgpool · HAProxy 같은 프록시로 나눈다**: 앱이 무엇이 최신이어야 하는지 모른 채 SQL만 보고 나눈다. 쓰고 바로 읽기를 가려내지 못한다.
- **replica를 쓰지 않는다**: 지금 부하로는 충분하다. 다만 학습 프로젝트로서 CQRS의 읽기 쪽을 따로 떼어 보는 것이 목표이고, 연결 하나로 되돌리기 쉽다(`<SVC>_DB_READ`를 비운다).

## 결과
- 조회 부하가 primary에서 빠진다. 대신 조회 API는 최종 일관이다.
- 복제가 끊기거나 replica가 죽으면 조회 API만 실패한다. 명령 · 사가는 영향이 없다. 되돌리는 법은 `<SVC>_DB_READ`를 비우고 서비스를 다시 띄우는 것이다.
- `statement_timeout`이 초 단위라 1초보다 짧게 끊을 수 없다.
