# F001. 모의 커머스 핵심 루프

- 상태: Proposed · 2026-12-04
- 관련: [ADR-0002](../adr/0002-discovery-and-config-server.md) · [ADR-0003](../adr/0003-order-saga-and-data-ownership.md) · [ADR-0004](../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0005](../adr/0005-outbox-relay.md) · [M1](../plan/M1-core-loop.md)

## 1. 한 줄 요약

관리자가 상품을 공개하고 재고를 입고한다. 회원은 장바구니에 담아 주문하고, 재고가 잡히면 결제 시한 안에 결제하고, 결제되면 배송이 시작돼 배송 완료로 끝난다. 결제하지 않으면 시한이 지나 주문이 만료되고 잡아 둔 재고가 풀린다.

- 재고 · 주문 · 결제 · 배송은 내 서비스가 소유한다. 실제 PG · 택배사에 요청을 보내지 않는다. 결제 승인은 모의 PG 규칙(§2)이 정한다.
- 서비스 사이의 상태 변경은 Kafka 이벤트로만 한다. 동기 HTTP는 조회에만 쓴다 (ADR-0003).
- 이 문서가 경계 · 데이터 · 이벤트 계약 · 불변식의 정본이다. 코드와 어긋나면 이 문서를 먼저 고친다.

## 2. 판매 규칙

| 항목 | 정한 것 |
|---|---|
| 상품 | 관리자가 `catalog`에 등록(`DRAFT`)하고 공개(`PUBLISHED`)한다. 상품 하나가 판매 단위 하나다 (옵션 · SKU 없음, M3) |
| 가격 | 원(KRW) 정수. 공개 때 정한 값이고 M1에는 바꾸는 API가 없다 (가격 변경은 M2) |
| 재고 | 상품마다 `inventory`가 가진다. 공개되면 0으로 생기고, 관리자가 입고해 늘린다 |
| 장바구니 | 회원마다 하나. 상품당 한 줄, 수량 1~99. 공개된 상품만 담는다 |
| 주문 | 장바구니 전체를 한 번에 주문한다. 한 주문은 1~20줄. 주문 때 배송지(받는 사람 · 연락처 · 주소)를 받는다 |
| 가격 고정 | 주문 줄의 단가는 주문을 받은 순간 `order`가 가진 상품 사본의 가격이다. 그 뒤 바뀌지 않는다 |
| 배송비 | 상품 금액 합이 50,000원 이상이면 0원, 아니면 3,000원 |
| 재고 예약 | 주문을 받으면 줄마다 재고를 잡는다. 한 줄이라도 모자라면 주문 전체를 거절한다 (일부 예약 없음) |
| 결제 시한 | 재고가 잡힌 때부터 30분. 시한이 지나면 주문이 만료되고 재고가 풀린다 |
| 결제 | 카드 한 가지. 같은 주문에 승인된 결제는 많아야 하나다. 거절되면 시한 안에서 다시 결제할 수 있다 |
| 모의 PG | 카드 번호 16자리. 끝 네 자리가 `0000`이면 `INSUFFICIENT_FUNDS`, `9999`면 `CARD_EXPIRED`로 거절하고, 나머지는 승인한다. 카드 번호는 끝 네 자리만 저장한다 |
| 취소 | M1은 결제 전(`AWAITING_PAYMENT`)에만 회원이 취소한다. 결제 후 취소 · 환불은 M2 |
| 배송 | 결제되면 배송 준비(`READY`)가 생긴다. 관리자가 송장 번호로 출고(`SHIPPED`)하고, 배송 완료(`DELIVERED`)를 찍는다 |
| 수수료 · 세금 · 쿠폰 | 없다 |

**값 표현**

- 금액 · 수량은 `Long` 하나를 감싼 값 타입(`Money` · `Quantity`, §3)으로 다룬다. 단위는 원과 개다. 부동소수점은 쓰지 않는다. JSON · DB에서는 정수다.
- 줄 금액은 `Money × Quantity → Money`로 계산하고 안에서 `Math.multiplyExact`를 쓴다. 넘치거나 주문 금액 상한(`10^11`원)을 넘으면 400.
- 시각은 UTC `Instant`. 결제 시한 판정은 `Clock`을 주입받는다.

## 3. 용어

이름을 새로 지을 때는 이 표를 먼저 본다. 없으면 여기에 먼저 더한다.

| 용어 | 영문 (코드) | 뜻 |
|---|---|---|
| 회원 | `user` | 가입한 사람. 역할은 `USER` 또는 `ADMIN` |
| 상품 | `product` | 판매 단위. `catalog`가 소유한다 |
| 공개 | `publish` | `DRAFT` → `PUBLISHED`. 공개돼야 담기 · 주문 · 입고가 된다 |
| 사본 | `product_copy` | 다른 서비스가 이벤트로 받아 둔 상품 값. 원본을 고치지 않는다 |
| 재고 | `stock_item` | 상품 하나의 수량. `available_quantity` + `reserved_quantity` |
| 가용 재고 | `available_quantity` | 지금 주문에 잡을 수 있는 수량 |
| 예약 재고 | `reserved_quantity` | 주문에 잡혀 결제를 기다리는 수량 |
| 입고 | `receive` | 관리자가 가용 재고를 늘린다. 총량이 는다 |
| 예약 | `reservation` · `reserve` | 주문 하나에 잡은 재고. 가용 → 예약 이동 |
| 확정 | `commit` | 결제된 주문의 예약 재고를 판매로 뺀다. 총량이 준다 |
| 해제 | `release` | 취소 · 만료된 주문의 예약 재고를 가용으로 돌린다 |
| 장바구니 줄 | `cart_line` | 회원 · 상품 · 수량 |
| 주문 | `order` | 회원의 구매 요청 하나. 상태는 §5.5 |
| 주문 줄 | `order_line` | 주문의 상품 · 단가 · 수량 · 줄 금액 |
| 상품 금액 | `items_amount` | 줄 금액의 합 |
| 배송비 | `shipping_fee` | §2 규칙으로 정한 금액 |
| 결제 금액 | `total_amount` | `items_amount + shipping_fee` |
| 결제 시한 | `payment_deadline` | 재고가 잡힌 시각 + 30분 |
| 만료 | `expire` | 결제 시한이 지나 `order`가 주문을 취소하는 일 |
| 결제 대상 | `payable_order` | `payment`가 받아 둔 "결제해도 되는 주문"의 사본 |
| 결제 | `payment` | 결제 시도 하나. `APPROVED` 또는 `DECLINED` |
| 배송 | `shipment` | 결제된 주문 하나의 배송 |
| 출고 | `ship` | `READY` → `SHIPPED`. 송장 번호가 붙는다 |
| 배송 완료 | `deliver` | `SHIPPED` → `DELIVERED` |

**값 타입 (`libs/contracts/vo`)**: 여러 서비스가 같은 뜻으로 쓰는 값이다. 한 서비스 안에서만 쓰는 값은 그 서비스의 `domain/<agg>/vo`에 둔다.

| 값 타입 | 감싸는 값 | 검증 |
|---|---|---|
| `UserId` | `String` (UUID) | 비어 있지 않다 |
| `ProductId` | `String` | `^P[0-9]{4,9}$` |
| `OrderId` | `String` (UUID) | UUID 형식 |
| `PaymentId` | `String` (UUID) | UUID 형식 |
| `ShipmentId` | `String` (UUID) | UUID 형식 |
| `Money` | `Long` (원) | `>= 0`, 덧셈 · 곱셈은 `Math.*Exact` |
| `Quantity` | `Long` (개) | `>= 0` |
| `OrderLineItem` | `ProductId` · `Quantity` | 수량 `> 0` |
| `ReservationRejectReason` · `PaymentDeclineReason` · `CancelReason` | enum | §7 |

## 4. 서비스 경계

| 서비스 | 소유하는 값 (이 서비스만 바꾼다) | 받아 두는 사본 | 하지 않는 일 |
|---|---|---|---|
| `user` | 회원, 비밀번호 해시, 역할, 토큰 발급 | - | 토큰 검증 (gateway가 한다) |
| `catalog` | 상품(이름 · 설명 · 가격 · 상태) | - | 재고 · 가격 계산 |
| `inventory` | 재고 수량, 재고 원장, 주문별 예약 | - | 주문 상태 판단, 가격 |
| `cart` | 장바구니 줄 | 상품 사본(표시 · 담기 검증) | 주문 만들기 |
| `order` | 주문 · 주문 줄 · 상태, 금액 계산, 결제 시한 · 만료 | 상품 사본(주문 검증 · 가격 고정) | 재고 수량, 결제 승인 |
| `payment` | 결제 시도와 승인 · 거절 결과 | 결제 대상(주문 사본) | 주문 상태 |
| `shipping` | 배송 · 송장 · 배송 상태 | 배송지(주문 사본) | 주문 상태 |

1. 서비스는 다른 서비스의 DB를 읽지 않는다. 필요한 값은 이벤트로 받아 사본을 두거나, 조회 API를 부른다.
2. 다른 서비스에 쓰기 HTTP를 보내지 않는다. M1의 서비스 간 동기 조회는 하나뿐이다: `order`가 주문을 받을 때 `cart`의 장바구니를 읽는다 (`GET lb://cart-service/internal/carts/{userId}`).
3. 관리자 기능은 같은 서비스의 `/api/admin/**` 경로다. gateway가 `ADMIN` 역할만 통과시킨다 (ADR-0004).
4. 사본은 원본과 늦게 맞는다. 사본으로 판단한 결과(예: 공개된 상품인지)는 늦은 사본 때문에 거절될 수 있다. 이것은 지연이지 오류가 아니다.

## 5. 데이터

DB는 서비스마다 하나다 (`commerce_<svc>`). 모든 DB에 `processed_event(consumer, event_id)` · `outbox`가 있다 (`V1__init.sql`). 행은 지우지 않는다 (§9-8). 단, 장바구니 줄은 회원이 지우는 값이라 예외다.

### 5.1 `commerce_user`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `app_user` | `user_id`, `email`, `password_hash`, `role`, `created_at` | PK `user_id`. `email` UNIQUE(소문자로 정규화). `role IN ('USER','ADMIN')` |

- 관리자는 설정 `commerce.user.admin-emails`(env)에 있는 이메일로 가입한 회원이다. 가입 때 한 번 정하고 바꾸는 API는 없다.

### 5.2 `commerce_catalog`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `product` | `product_id`, `name`, `description`, `price`, `status`, `created_at`, `published_at` | PK `product_id`. `price > 0`. 상태 `DRAFT` → `PUBLISHED`. `PUBLISHED`이면 `published_at` NOT NULL |

- `product_id`는 `catalog`가 시퀀스로 매긴다 (`P0001` …).

### 5.3 `commerce_inventory`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `stock_item` | `product_id`, `available_quantity`, `reserved_quantity`, `version` | PK `product_id`. 두 수량 `>= 0` (CHECK) |
| `reservation` | `order_id`, `user_id`, `status`, `reserved_at`, `closed_at` | PK `order_id`. 상태 `RESERVED` → `COMMITTED` · `RELEASED`. 끝 상태이면 `closed_at` NOT NULL |
| `reservation_line` | `order_id`, `product_id`, `quantity` | PK (`order_id`, `product_id`). `quantity > 0` |
| `stock_event` | `product_id`, `seq`, `event_type`, `available_delta`, `reserved_delta`, `ref_id`, `occurred_at` | append-only 원장. PK (`product_id`, `seq`). (`event_type`, `ref_id`, `product_id`) UNIQUE |

**재고 원장 (`stock_event`)**

| `event_type` | 언제 | `available_delta` | `reserved_delta` | `ref_id` |
|---|---|---|---|---|
| `RECEIVE` | 관리자 입고 | `+q` | 0 | 입고 요청의 `Idempotency-Key` |
| `RESERVE` | 주문 예약 | `-q` | `+q` | `orderId` |
| `RELEASE` | 취소 · 만료로 해제 | `+q` | `-q` | `orderId` |
| `COMMIT` | 결제로 확정 | 0 | `-q` | `orderId` |

- 상품마다 `available_delta` 합은 `available_quantity`, `reserved_delta` 합은 `reserved_quantity`와 같다.
- 총량(`available + reserved`)을 바꾸는 줄은 `RECEIVE`(+)와 `COMMIT`(-)뿐이다 (§9-1).
- **예약은 한 트랜잭션이다.** 주문의 줄을 `product_id` 오름차순으로 `SELECT … FOR UPDATE`로 잠그고, 순수 함수(`reserve`)가 줄마다 가용 재고가 충분한지 판단한다. 모두 충분하면 줄마다 조건부 UPDATE(`available_quantity >= q`)를 하고, 하나라도 모자라면 아무 수량도 바꾸지 않고 거절한다. 잠금 순서가 같아 두 주문이 서로를 기다리지 않는다.
- `seq`는 그 `stock_item` 행을 잠근 뒤 `max(seq) + 1`로 매긴다.

### 5.4 `commerce_cart`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `cart_line` | `user_id`, `product_id`, `quantity`, `added_at`, `updated_at` | PK (`user_id`, `product_id`). `quantity` 1~99. 회원당 20줄 이하 |
| `product_copy` | `product_id`, `name`, `price`, `published_at` | `catalog.product.published.v1` 사본 |

### 5.5 `commerce_order`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `orders` | `order_id`, `user_id`, `status`, `items_amount`, `shipping_fee`, `total_amount`, `recipient_name`, `recipient_phone`, `address`, `idempotency_key`, `payment_deadline`, `reject_reason`, `cancel_reason`, `placed_at`, `version` | PK `order_id`. (`user_id`, `idempotency_key`) UNIQUE. `total_amount = items_amount + shipping_fee`. 상태와 사유 · 시한의 짝을 CHECK로 |
| `order_line` | `order_id`, `line_no`, `product_id`, `product_name`, `unit_price`, `quantity`, `line_amount` | PK (`order_id`, `line_no`). `line_amount = unit_price × quantity`. (`order_id`, `product_id`) UNIQUE |
| `order_event` | `order_id`, `seq`, `event_type`, `detail`, `occurred_at` | append-only. PK (`order_id`, `seq`) |
| `product_copy` | `product_id`, `name`, `price`, `published_at` | `catalog.product.published.v1` 사본 |

**주문 상태**

```mermaid
stateDiagram-v2
  [*] --> PENDING: 주문 접수
  PENDING --> AWAITING_PAYMENT: reservation.reserved
  PENDING --> REJECTED: reservation.rejected
  AWAITING_PAYMENT --> PAID: payment.approved
  AWAITING_PAYMENT --> CANCELLED: 회원 취소 · 결제 시한 만료
  PAID --> SHIPPED: shipment.shipped
  SHIPPED --> DELIVERED: shipment.delivered
```

| 상태 | 뜻 | 사유 · 시한 |
|---|---|---|
| `PENDING` | 접수했고 재고 예약을 기다린다 | - |
| `REJECTED` | 재고가 모자라 거절됐다 (끝) | `reject_reason` NOT NULL |
| `AWAITING_PAYMENT` | 재고가 잡혔고 결제를 기다린다 | `payment_deadline` NOT NULL |
| `CANCELLED` | 결제 전에 취소 · 만료됐다 (끝) | `cancel_reason` NOT NULL (`USER_REQUESTED` · `PAYMENT_EXPIRED`) |
| `PAID` | 결제됐다 | - |
| `SHIPPED` | 출고됐다 | - |
| `DELIVERED` | 배송 완료 (끝) | - |

- 상태는 위 화살표로만 바뀐다. 전이마다 `order_event` 한 줄을 같은 트랜잭션에 쓴다.
- 상태 변경은 조건부 UPDATE(`WHERE order_id = ? AND status = ?`)로 한다. 0행이면 이미 다른 전이가 일어난 것이다 (§8.3).

### 5.6 `commerce_payment`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `payable_order` | `order_id`, `user_id`, `amount`, `payment_deadline`, `status`, `updated_at` | PK `order_id`. 상태 `OPEN` → `PAID` · `CLOSED` |
| `payment` | `payment_id`, `order_id`, `user_id`, `amount`, `status`, `decline_reason`, `card_last4`, `idempotency_key`, `requested_at` | PK `payment_id`. (`user_id`, `idempotency_key`) UNIQUE. `status IN ('APPROVED','DECLINED')`. `order_id`마다 `APPROVED`는 하나 (부분 UNIQUE 인덱스) |

- 결제 요청은 한 트랜잭션이다. `payable_order`가 `OPEN`이고 시한 전이고 그 회원의 것이며 금액이 같을 때만 모의 PG를 부른다. 승인이면 `payable_order`를 `PAID`로 조건부 UPDATE하고 `payment`(`APPROVED`)와 outbox를 쓴다.
- 모의 PG는 순수 함수다(§9-10). 외부 호출이 아니므로 트랜잭션 안에서 부른다.

### 5.7 `commerce_shipping`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `shipment` | `shipment_id`, `order_id`, `user_id`, `recipient_name`, `recipient_phone`, `address`, `status`, `tracking_no`, `created_at`, `shipped_at`, `delivered_at` | PK `shipment_id`. `order_id` UNIQUE. 상태 `READY` → `SHIPPED` → `DELIVERED`. 상태와 시각 · 송장의 짝을 CHECK로 |
| `shipment_event` | `shipment_id`, `seq`, `event_type`, `occurred_at` | append-only |

## 6. 진입점 API (gateway 뒤)

인증이 필요한 요청은 gateway가 JWT를 검증하고 `X-User-Id`를 넣는다. `/api/admin/**`은 gateway가 토큰의 `scope`에 `ADMIN`이 있을 때만 통과시킨다 (ADR-0004). 버전은 헤더 `X-API-Version`(없으면 1, ADR-0006). 쓰기 요청 중 재시도가 돈 · 재고를 바꾸는 것은 `Idempotency-Key` 헤더가 필수다.

| 메서드 · 경로 | 서비스 | 인증 | 응답 |
|---|---|---|---|
| `POST /api/auth/signup` | user | 없음 | 201 `userId` |
| `POST /api/auth/login` | user | 없음 | 200 `accessToken` |
| `GET /api/users/me` | user | 회원 | 200 |
| `GET /api/products` · `GET /api/products/{productId}` | catalog | 없음 | 200 (`PUBLISHED`만) |
| `POST /api/admin/products` | catalog | 관리자 | 201 `DRAFT` |
| `POST /api/admin/products/{productId}/publish` | catalog | 관리자 | 200 `PUBLISHED` |
| `POST /api/admin/inventory/{productId}/receipts` (`Idempotency-Key`) | inventory | 관리자 | 200 수량 |
| `GET /api/admin/inventory/{productId}` | inventory | 관리자 | 200 가용 · 예약 |
| `GET /api/carts/me` | cart | 회원 | 200 줄 · 사본 가격 합 |
| `PUT /api/carts/me/lines/{productId}` | cart | 회원 | 200 (수량을 정한다) |
| `DELETE /api/carts/me/lines/{productId}` | cart | 회원 | 204 |
| `POST /api/orders` (`Idempotency-Key`) | order | 회원 | 202 `orderId` · `PENDING` |
| `GET /api/orders?status=&cursor=` · `GET /api/orders/{orderId}` | order | 회원 | 200 (자기 주문만) |
| `POST /api/orders/{orderId}/cancel` | order | 회원 | 200 `CANCELLED` |
| `POST /api/payments` (`Idempotency-Key`) | payment | 회원 | 200 `APPROVED` · `DECLINED` |
| `GET /api/payments?orderId=` | payment | 회원 | 200 |
| `GET /api/shipments?orderId=` | shipping | 회원 | 200 |
| `POST /api/admin/shipments/{shipmentId}/ship` | shipping | 관리자 | 200 `SHIPPED` |
| `POST /api/admin/shipments/{shipmentId}/deliver` | shipping | 관리자 | 200 `DELIVERED` |

**서비스 내부 조회 (gateway에 열지 않는다)**

| 메서드 · 경로 | 서비스 | 부르는 곳 |
|---|---|---|
| `GET /internal/carts/{userId}` | cart | order (주문 접수) |

**오류**

| HTTP | 코드 예 | 언제 |
|---|---|---|
| 400 | `INVALID_REQUEST` | VO로 만들 수 없는 값, 헤더 누락 |
| 401 | - | 토큰 없음 · 만료 (gateway) |
| 403 | - | 관리자 경로에 회원 토큰 (gateway) |
| 404 | `PRODUCT_NOT_FOUND` · `ORDER_NOT_FOUND` · `SHIPMENT_NOT_FOUND` | 없거나 남의 것 |
| 409 | `INVALID_ORDER_STATE` · `PAYMENT_NOT_ALLOWED` | 지금 상태에서 할 수 없는 일 |
| 422 | `CART_EMPTY` · `CART_LINE_LIMIT` · `IDEMPOTENCY_KEY_REUSED` · `PRODUCT_NOT_ORDERABLE` | 규칙 위반 |
| 503 | `CART_UNAVAILABLE` | 주문 접수 중 장바구니 조회 실패 |

- 같은 (회원, `Idempotency-Key`)에 본문이 같으면 처음 응답을 돌려주고, 다르면 422 `IDEMPOTENCY_KEY_REUSED`.
- 결제 거절은 오류가 아니다. 200에 `DECLINED`와 사유를 담는다.

## 7. 이벤트 계약

토픽 이름은 `commerce.<context>.<subject>.<event>.v<N>`(공유 브로커에서 다른 저장소와 겹치지 않게 `commerce.`를 붙인다, ADR-0008), 값은 JSON envelope(`eventId`, `eventType`, `schemaVersion`, `occurredAt`, `producer`, `payload`)다. DB 변경과 함께 나가는 이벤트는 **전부 outbox를 거친다** (ADR-0005). 상수는 `CommerceTopics`, 페이로드는 `libs/contracts`의 `<Event>V1`, `eventId`는 `EventIds`가 아래 규칙으로 만든다. 모든 `eventId`는 64자 이하다.

소비자의 멱등 기록 `processed_event(consumer, event_id)`의 `consumer`는 `<서비스 이름>.<리스너 이름>`이고, 리스너 이름은 토픽의 `<subject>-<event>`다. 컨슈머 그룹은 `commerce-<서비스 이름>`이다 (예: `inventory-service.order-placed`). 한 번 정한 값은 바꾸지 않는다.

| 토픽 | 파티션 | 발행 | 소비 | 키 | `eventId` | payload 요지 |
|---|---|---|---|---|---|---|
| `commerce.catalog.product.published.v1` | 3 | catalog | inventory, cart, order | `productId` | `product-published:<productId>` | `productId`, `name`, `price`, `publishedAt` |
| `commerce.order.order.placed.v1` | 6 | order | inventory | `orderId` | `order-placed:<orderId>` | `orderId`, `userId`, `lines[]`(`productId`, `quantity`) |
| `commerce.inventory.reservation.reserved.v1` | 6 | inventory | order | `orderId` | `reservation-reserved:<orderId>` | `orderId`, `reservedAt` |
| `commerce.inventory.reservation.rejected.v1` | 6 | inventory | order | `orderId` | `reservation-rejected:<orderId>` | `orderId`, `reason`(`OUT_OF_STOCK` · `UNKNOWN_PRODUCT`), `shortages[]`(`productId`, `requested`, `available`) |
| `commerce.order.order.confirmed.v1` | 6 | order | payment, cart | `orderId` | `order-confirmed:<orderId>` | `orderId`, `userId`, `totalAmount`, `paymentDeadline`, `productIds[]` |
| `commerce.payment.payment.approved.v1` | 6 | payment | order | `orderId` | `payment-approved:<orderId>` | `paymentId`, `orderId`, `amount`, `approvedAt` |
| `commerce.payment.payment.declined.v1` | 6 | payment | order | `orderId` | `payment-declined:<paymentId>` | `paymentId`, `orderId`, `reason`(`INSUFFICIENT_FUNDS` · `CARD_EXPIRED`), `declinedAt` |
| `commerce.order.order.paid.v1` | 6 | order | inventory, shipping | `orderId` | `order-paid:<orderId>` | `orderId`, `userId`, `lines[]`, `recipientName`, `recipientPhone`, `address`, `paidAt` |
| `commerce.order.order.cancelled.v1` | 6 | order | inventory, payment | `orderId` | `order-cancelled:<orderId>` | `orderId`, `userId`, `reason`(`USER_REQUESTED` · `PAYMENT_EXPIRED`), `cancelledAt` |
| `commerce.shipping.shipment.shipped.v1` | 6 | shipping | order | `orderId` | `shipment-shipped:<shipmentId>` | `shipmentId`, `orderId`, `trackingNo`, `shippedAt` |
| `commerce.shipping.shipment.delivered.v1` | 6 | shipping | order | `orderId` | `shipment-delivered:<shipmentId>` | `shipmentId`, `orderId`, `deliveredAt` |

**파티션 키의 이유**

- 주문 흐름의 이벤트는 모두 `orderId`로 묶는다. 한 주문의 사가가 토픽마다 한 파티션에서 순서대로 처리된다.
- 토픽이 다르면 순서가 보장되지 않는다. 그래도 순서가 꼬이지 않는 것은 각 이벤트가 앞 단계를 **받은 뒤에만** 나가기 때문이다: `order.cancelled` · `order.paid`는 `order`가 `reservation.reserved`를 받은 뒤(`AWAITING_PAYMENT`)에만 나가고, 그 `reserved`는 `inventory`가 `order.placed`를 처리한 결과다. 그래서 `inventory`는 확정 · 해제를 받을 때 예약이 늘 먼저 있다.
- 여러 주문이 같은 상품 재고를 동시에 잡는 경쟁은 파티션이 아니라 `stock_item` 행 잠금과 조건부 UPDATE가 막는다 (§5.3).
- 상품은 `productId`로 묶는다.
- **파티션 수는 늘리지 않는다.** 정본은 `CommerceTopics.PARTITIONS`이고 `infra/kafka/topics.txt`를 거기서 만든다.

필드는 추가만 한다. 삭제 · 의미 변경은 `v{N+1}` 토픽이다. enum 값을 더하는 것은 하위 호환이 아니다. 소비자를 먼저 배포한다.

**DLT.** 소비하는 토픽마다 `{topic}.DLT`를 원본과 같은 파티션 수로 둔다. 재시도해도 결과가 같은 레코드 오류(역직렬화 실패, 계약 위반)만 지수 백오프 뒤 DLT로 간다. DB · 브로커 장애는 ack하지 않고 재시도한다 (§9-11).

## 8. 흐름

### 8.1 상품 공개 · 입고

```mermaid
sequenceDiagram
  participant A as 관리자
  participant CA as catalog
  participant IN as inventory
  participant CT as cart
  participant OR as order
  A->>CA: POST /api/admin/products
  CA-->>A: 201 DRAFT
  A->>CA: POST /api/admin/products/{id}/publish
  CA->>CA: DRAFT → PUBLISHED + outbox (한 트랜잭션)
  CA-)IN: catalog.product.published.v1
  CA-)CT: catalog.product.published.v1
  CA-)OR: catalog.product.published.v1
  IN->>IN: stock_item(0, 0) + processed_event
  CT->>CT: product_copy upsert + processed_event
  OR->>OR: product_copy upsert + processed_event
  A->>IN: POST /api/admin/inventory/{id}/receipts
  IN->>IN: available += q + stock_event(RECEIVE) (한 트랜잭션)
```

- 공개되지 않은 상품의 입고는 404다 (`stock_item`이 아직 없다).

### 8.2 장바구니 → 주문 → 재고 예약 → 결제 → 배송

```mermaid
sequenceDiagram
  participant U as 회원
  participant CT as cart
  participant OR as order
  participant IN as inventory
  participant PA as payment
  participant SH as shipping
  U->>CT: PUT /api/carts/me/lines/{productId}
  U->>OR: POST /api/orders (Idempotency-Key, 배송지)
  OR->>CT: GET /internal/carts/{userId}
  OR->>OR: 사본으로 검증 · 가격 고정 · 금액 계산 + orders(PENDING) + order_line + outbox
  OR-->>U: 202 PENDING
  OR-)IN: order.order.placed.v1
  alt 재고 충분
    IN->>IN: 줄마다 가용 → 예약 + reservation(RESERVED) + stock_event + outbox
    IN-)OR: inventory.reservation.reserved.v1
    OR->>OR: PENDING → AWAITING_PAYMENT, 결제 시한 + outbox
    OR-)PA: order.order.confirmed.v1
    OR-)CT: order.order.confirmed.v1
    PA->>PA: payable_order(OPEN)
    CT->>CT: 주문한 상품의 줄을 지운다
    U->>PA: POST /api/payments (Idempotency-Key, orderId, 카드)
    PA->>PA: 모의 PG 승인 + payment(APPROVED) + payable_order PAID + outbox
    PA-->>U: 200 APPROVED
    PA-)OR: payment.payment.approved.v1
    OR->>OR: AWAITING_PAYMENT → PAID + outbox
    OR-)IN: order.order.paid.v1
    OR-)SH: order.order.paid.v1
    IN->>IN: 예약 → 판매 확정 (reserved -= q) + reservation COMMITTED
    SH->>SH: shipment(READY)
  else 재고 부족
    IN-)OR: inventory.reservation.rejected.v1
    OR->>OR: PENDING → REJECTED + 사유
  end
```

**주문 접수 (order, 한 트랜잭션 + 그 앞의 조회 하나)**

1. 같은 (회원, `Idempotency-Key`)가 있으면 본문을 비교해 처음 응답 또는 422를 돌려준다.
2. `cart`에서 장바구니를 읽는다 (timeout 명시). 실패하면 503 `CART_UNAVAILABLE`, 비었으면 422 `CART_EMPTY`.
3. 줄마다 `order`의 상품 사본을 찾는다. 사본이 없으면 422 `PRODUCT_NOT_ORDERABLE`. 단가는 사본의 가격이다 (장바구니의 가격이 아니다).
4. 순수 함수가 줄 금액 · 상품 금액 · 배송비 · 결제 금액을 계산한다.
5. `orders`(`PENDING`) · `order_line` · `order_event`(`PLACED`) · outbox(`order.order.placed.v1`)를 한 트랜잭션에 쓴다.

**재고 예약 (inventory, 한 트랜잭션)**: §5.3. 성공이면 `reservation`(`RESERVED`) · `reservation_line` · 줄마다 `stock_event`(`RESERVE`) · outbox(`reserved`), 거절이면 `processed_event` · outbox(`rejected`)만 쓴다. `stock_item`이 없는 상품(공개 사본이 아직 안 온 경우)은 `UNKNOWN_PRODUCT`로 거절한다.

**결제 대기 (order)**: `reserved`를 받으면 `AWAITING_PAYMENT`로 바꾸고 `payment_deadline = reservedAt + 30분`을 적는다. 시한은 `inventory`가 예약한 시각에서 센다.

**결제 (payment, 한 트랜잭션)**

1. 같은 (회원, `Idempotency-Key`)가 있으면 처음 결과를 돌려준다.
2. `payable_order`가 없거나 남의 것이면 404, `OPEN`이 아니거나 `Clock`의 지금이 시한을 지났으면 409 `PAYMENT_NOT_ALLOWED`. 요청 금액은 받지 않는다. `payable_order.amount`로 결제한다.
3. 모의 PG(순수 함수)가 승인 · 거절을 정한다.
4. 승인: `payable_order`를 `OPEN → PAID`로 조건부 UPDATE(0행이면 409), `payment`(`APPROVED`), outbox(`approved`). 거절: `payment`(`DECLINED`), outbox(`declined`). `payable_order`는 `OPEN`에 남는다.

**결제 반영 (order)**: `approved`를 받으면 `AWAITING_PAYMENT → PAID`, outbox(`order.order.paid.v1`). `declined`는 `order_event`(`PAYMENT_DECLINED`)만 남기고 상태를 바꾸지 않는다.

**확정 (inventory)**: `paid`를 받으면 `reservation`을 `RESERVED → COMMITTED`로 바꾸고 줄마다 `reserved_quantity -= q`, `stock_event`(`COMMIT`).

**배송 (shipping → order)**: `paid`를 받으면 `shipment`(`READY`)를 만든다. 관리자가 출고하면 `SHIPPED` + outbox(`shipped`) → `order`가 `PAID → SHIPPED`. 배송 완료하면 `DELIVERED` + outbox(`delivered`) → `order`가 `SHIPPED → DELIVERED`.

### 8.3 취소 · 만료

```mermaid
sequenceDiagram
  participant U as 회원
  participant OR as order
  participant IN as inventory
  participant PA as payment
  alt 회원 취소
    U->>OR: POST /api/orders/{id}/cancel
  else 결제 시한 만료
    OR->>OR: 만료 스캐너가 시한 + 유예가 지난 AWAITING_PAYMENT 를 찾는다
  end
  OR->>OR: AWAITING_PAYMENT → CANCELLED + 사유 + outbox (조건부 UPDATE)
  OR-)IN: order.order.cancelled.v1
  OR-)PA: order.order.cancelled.v1
  IN->>IN: 예약 → 가용 + reservation RELEASED + stock_event(RELEASE)
  PA->>PA: payable_order OPEN → CLOSED
```

- 회원 취소는 `AWAITING_PAYMENT`에서만 된다. 다른 상태면 409 `INVALID_ORDER_STATE`.
- **만료 스캐너**는 `order`에 하나 돈다. 주기마다 `status = 'AWAITING_PAYMENT' AND payment_deadline + 유예 < now` 인 주문을 찾아 주문마다 한 트랜잭션으로 취소한다. 유예는 5분이다 (`commerce.order.expiry-grace`). 만료 판정은 순수 함수이고 `Clock`을 주입받는다.
- 유예를 두는 이유: `payment`는 시한까지 결제를 받는다. 시한 직전에 승인된 결제의 이벤트가 `order`에 닿기 전에 만료가 먼저 일어나지 않게 한다.
- 취소와 결제 승인이 겹치면 `order`의 조건부 UPDATE가 먼저 커밋된 쪽 하나만 통과시킨다. 취소가 먼저 됐는데 승인 이벤트가 늦게 오면 `order`는 상태를 바꾸지 않고 `order_event`(`PAYMENT_AFTER_CANCEL`)를 남긴다. 그 결제의 환불은 M2다 (§12-1).

## 9. 정합성 불변식

이 규칙이 깨지면 오류 없이 **재고나 돈이 생기거나 사라진다.** 리뷰에서 가장 먼저 본다. `CLAUDE.md` "가장 중요한 규칙 2"는 이 절의 요약이다. 어긋나면 이 절이 정본이다.

1. **재고 총량.** 상품마다 `available_quantity + reserved_quantity`는 입고(`RECEIVE`)로만 늘고 판매 확정(`COMMIT`)으로만 준다. 예약 · 해제는 둘 사이를 옮길 뿐이다. `stock_event`의 델타 합이 현재 수량과 같다.
2. **재고는 음수가 되지 않는다.** 수량 변경은 조건부 UPDATE와 CHECK 제약으로 막는다. 못 바꾸면 거절이다.
3. **한 값의 소유자는 한 서비스다.** 재고는 `inventory`, 주문 상태와 금액은 `order`, 결제 결과는 `payment`, 배송 상태는 `shipping`, 상품은 `catalog`만 바꾼다. 다른 서비스는 이벤트로 받아 사본만 가진다 (ADR-0003).
4. **재고를 잡지 않은 주문은 결제받지 않는다.** `order.order.confirmed`는 `inventory.reservation.reserved`를 받은 주문에만 나가고, `payment`는 `payable_order`가 `OPEN`인 주문만 결제한다.
5. **잡은 재고는 반드시 풀리거나 팔린다.** `reservation`은 `RESERVED`에서 `COMMITTED`(결제) 또는 `RELEASED`(취소 · 만료)로 끝난다. `AWAITING_PAYMENT` 주문은 결제되거나 시한 + 유예 뒤 만료된다.
6. **금액은 계산으로만 정한다.** `line_amount = unit_price × quantity`, `items_amount = Σ line_amount`, `total_amount = items_amount + shipping_fee`. 승인된 결제 금액은 그 주문의 `total_amount`와 같고, 한 주문에 승인된 결제는 많아야 하나다.
7. **주문 가격은 고정이다.** 주문 줄의 단가는 접수 때 사본의 가격이고, 그 뒤 상품 가격이 바뀌어도 바뀌지 않는다.
8. **상태는 전이로만 바뀐다.** `orders` · `reservation` · `payment` · `shipment` · 원장 행은 지우지 않는다. 바뀐 이유는 `*_event`에 남긴다.
9. **멱등 ID는 결정적이다.** `eventId`는 §7의 규칙으로 만든다. 재처리 중복은 PK · UNIQUE와 `processed_event`가 흡수하고, 멱등 기록은 도메인 변경과 같은 트랜잭션이다.
10. **계산 함수는 순수 함수다**: 금액 · 배송비 계산, 재고 예약 판정, 결제 시한 · 만료 판정, 모의 PG 판정. I/O · 시계 · 난수를 직접 부르지 않는다. "현재 시각"은 `Clock` 주입.
11. **장애 시 건너뛰지 않는다.** DB에 쓰지 못하면 그 레코드를 ack하지 않고 재시도한다. 지연은 허용하되 이벤트 누락은 허용하지 않는다.

## 10. 마일스톤

| 마일스톤 | 목표 | 계획 |
|---|---|---|
| M0 | 골격 · 배선 · 이 문서 | [M0](../plan/M0-bootstrap.md) |
| M1 | 핵심 루프: 상품 공개 → 장바구니 → 주문 → 예약 → 결제 → 배송 완료, 취소 · 만료 | [M1](../plan/M1-core-loop.md) |
| M2 | 결제 후 취소 · 환불, 가격 변경 · 판매 중지, 늦은 승인의 환불 | - |
| M3 | 상품 옵션(SKU), 쿠폰, 부하 테스트 | - |
| M4 | 콘솔(프런트엔드) | - |

## 11. 하지 않는 것

- 실제 PG · 은행 · 택배사 연동. 카드 번호 전체 저장.
- 실제 개인정보. 배송지는 임의 값이다.
- 다중 통화 · 세금 · 수수료 · 포인트.
- 판매자가 여럿인 오픈마켓. 판매자는 관리자 하나다.

## 12. 미결

| # | 항목 | 제안 | 막는 곳 |
|---|---|---|---|
| 1 | 취소 · 만료된 주문에 늦게 온 결제 승인 | `payment.refund` 흐름으로 환불한다. M1은 `order_event`에 남기고 지표로 센다 | M2 |
| 2 | 장바구니를 비우는 시점 | 재고가 잡힌 뒤(`order.confirmed`). 거절된 주문은 장바구니가 그대로 남는다 | M1 (확정 전 사용자 확인) |
| 3 | 회원당 결제 대기 주문 수 상한 | 5개. 재고를 묶어 두는 남용을 막는다 | M2 |
