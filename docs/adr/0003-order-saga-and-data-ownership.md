# ADR-0003. 재고는 inventory, 주문 상태는 order, 결제 결과는 payment가 갖고 주문은 사가로 흐른다

- 상태: Proposed · 2026-12-04
- 관련: [F001 §4 · §7 · §8 · §9](../design/F001-core-commerce-loop.md), [ADR-0002](0002-discovery-and-config-server.md), [ADR-0005](0005-outbox-relay.md), [ADR-0010](0010-read-replica-for-query-api.md), `CLAUDE.md` "가장 중요한 규칙 1 · 2"

## 맥락
- 주문 하나에 `order` · `inventory` · `payment` · `shipping` 넷이 걸린다. 상태 변경은 Kafka로만 하므로(규칙 1) 한 트랜잭션으로 묶을 수 없다.
- 재고를 두 서비스가 고치면 총량 보존(F001 §9-1)을 증명할 곳이 없어진다.
- 결제는 회원이 직접 요청하는 동기 행위다. 결과를 바로 돌려줘야 한다.

## 결정
- **재고 수량 · 예약은 `inventory`만 바꾼다.** `order`는 재고를 묻지 않는다.
- **주문 상태 · 금액 · 결제 시한은 `order`만 바꾼다.** 만료도 `order`가 판정한다.
- **결제 승인 · 거절은 `payment`만 정한다.** 결제 API는 `payment`의 진입점이고 동기로 결과를 준다. `order`는 결과를 이벤트로 받는다.
- **주문은 코레오그래피 사가로 흐른다**: `order.placed` → `reservation.reserved / rejected` → `order.confirmed` → (회원의 결제 요청) → `payment.approved`(거절이면 `payment.declined`, 주문 상태는 그대로) → `order.paid` → 재고 확정 · 배송 생성 → `shipment.shipped / delivered`. 취소 · 만료는 `order.cancelled` → 재고 해제 · 결제 대상 닫기. 오케스트레이터 서비스는 두지 않는다.
- **재고를 잡지 않은 주문은 결제받지 않는다.** `payment`는 `order.confirmed`로 받은 `payable_order`가 `OPEN`일 때만 결제한다.
- **보상은 재고 해제 하나다.** M1에는 결제 후 취소가 없어 환불 보상이 없다. 취소 · 만료와 결제 승인이 겹치는 경우만 남고, 이는 M2의 환불로 닫는다 (F001 §8.3 · §12-1).
- **파티션 키는 `orderId`**다. 같은 상품을 여러 주문이 잡는 경쟁은 `stock_item` 행 잠금(`product_id` 순)과 조건부 UPDATE가 막는다.
- **서비스 간 동기 조회는 주문 접수 때 `cart` 하나**다. 그 밖의 값(상품 가격 · 공개 여부)은 이벤트로 받은 사본을 쓴다.

## 대안
- **결제를 사가 안의 자동 단계로 둔다 (`order.confirmed`를 받으면 `payment`가 바로 승인)**: 흐름이 한 줄로 이어지지만 "회원이 결제하기까지 기다리는 상태"와 결제 시한 · 만료를 다룰 일이 없어진다.
- **`order`가 오케스트레이터로 사가 상태 기계를 갖는다**: 흐름이 한 곳에 보이지만 이미 주문 상태 기계가 그 역할을 한다. 단계가 늘면 다시 본다.
- **재고를 주문 접수 때 동기로 잡는다 (`order` → `inventory` HTTP)**: 응답에 바로 결과가 보이지만 쓰기 HTTP가 되어 규칙 1과 어긋난다.
- **장바구니를 이벤트로 `order`에 넘긴다 (`cart.checked-out`)**: 동기 조회가 없어지지만 주문 접수 응답이 장바구니 이벤트 처리에 기대고, 멱등 키를 두 서비스가 나눠 갖는다.

## 결과
- 주문 API는 202로 접수만 한다. 결제 가능 여부는 주문 조회(`AWAITING_PAYMENT`)로 확인한다.
- 만료와 결제 승인이 겹치는 경우를 유예(5분)로 줄이지만 없애지는 못한다. 유예는 승인 이벤트의 지연이 유예보다 짧을 때만 막고, 회원 취소에는 유예가 없다 (F001 §8.3). 남은 경우는 `order_event`로 남고 M2에서 환불한다.
- `cart`가 죽어 있으면 주문을 받지 못한다 (503). 다른 단계는 이벤트라 지연될 뿐 멈추지 않는다.
