# M4-04. 주문 흐름: 접수 · 결제 · 주문 내역 · 취소 · 배송 조회

> 근거: [F001 §2 · §5.5 · §5.6 · §5.7 · §6 · §8.2 · §8.3](../../design/F001-core-commerce-loop.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [M4 "화면 기준"](../M4-console.md). 선행: M4-03.
> 끝나면: 회원이 장바구니에서 주문서를 내고, 재고가 잡히면 결제하고, 주문 내역에서 상태 · 결제 · 배송을 본다. 결제 전 취소와 만료가 화면에 보인다. 더미 백엔드 위에서 돈다.

## 단계

- [x] 1. `contract`: `OrderId`의 형식(UUID) `CommerceRules.isOrderId` (Claude)
- [x] 2. `core`: 주문 목록의 `OrderQuery` · `OrderPage`(`status` · `cursor`), 라우트 `/checkout` · `/orders/{orderId}`, 주문 내역 주소의 `status`(`OrderListParams`), 규칙(`OrderRules` · `OrderProgress` · `AddressRules`), 남은 시간 포맷, 문구(`OrderText` · `PaymentText` · `ShipmentText` · `CheckoutText`) + 테스트 (Claude)
- [x] 3. `demo`: 주문 목록의 커서 페이지(`orderPage` · `OrderCursor`) + 테스트 (Claude)
- [x] 4. `web`: 장바구니의 주문하기, 주문서, 주문 상세(진행 단계 · 상태 안내 · 결제 시한 · 카드 결제 · 취소 · 배송 조회 · 결제 내역), 주문 내역(상태 필터 · 더 보기) (Claude)
- [x] 5. `client/README.md`, 확인과 스크린샷 (Claude)

## 확인 기준

- `client/`에서 `./gradlew clean allTests :web:jsBrowserDistribution`이 통과한다.
- 개발 서버(`http://localhost:19630`) + 헤드리스 Chrome으로 데스크톱(1440px) · 390px에서 담기 → 주문서 → 접수 → 결제(거절 뒤 다시) → 주문 내역 → 배송 조회가 돌고 콘솔 오류가 없다. 거절 · 취소 · 만료가 화면에 보인다.
- 768px 이하에서 가로로 넘치지 않고, 키보드만으로 주문 한 바퀴를 돈다.

## 규칙과 테스트

| 규칙 (F001) | 순수 함수 | 테스트 |
|---|---|---|
| `OrderId`는 UUID 형식 (§3) | `contract` `CommerceRules.isOrderId` | `ContractTest` · `OrderFlowTest` |
| 결제는 `AWAITING_PAYMENT`이고 시한 전일 때만 (§5.6 · §8.2) | `core` `OrderRules.canPay` · `isOverdue` | `OrderFlowTest` |
| 취소는 결제 전(`AWAITING_PAYMENT`)에만, 배송은 결제 뒤에만 (§2 · §8.3) | `core` `OrderRules.canCancel` · `hasShipment` | `OrderFlowTest` |
| 주문 상태는 §5.5의 화살표로만 간다. `REJECTED` · `CANCELLED`는 그 자리에서 끝난다 | `core` `OrderProgress.steps` | `OrderFlowTest` |
| 결제 시한까지 남은 시간 (§2) | `core` `PaymentWindow.remainingMillis` · `Format.countdown` | `RuleTest` · `OrderFlowTest` |
| 배송지는 받는 사람 · 연락처 · 주소 셋 다 있어야 한다 (§2) | `core` `AddressRules.missing` | `OrderFlowTest` |
| 주문 목록: `status`로 좁히고 `cursor`로 잇는다, 틀린 `cursor`는 400 (§6) | `demo` `orderPage` · `OrderCursor` | `OrderTest` |
| 상태 · 사유마다 문구가 따로 있다 (거절 2 · 취소 2 · 결제 거절 2) | `core` `OrderText` · `PaymentText` | `OrderFlowTest` |

## 기록

- **확인한 것** (2026-12-07, JDK 25, Windows):
  - `clean allTests`: 202건 통과 (`contract` 9 · `core` 36 · `demo` 56, 각각 jvm과 js).
  - `:web:jsBrowserDistribution`: 통과. `commerce-console.js` 약 1.08MiB (03은 975KiB).
  - 개발 서버 + 헤드리스 Chrome(CDP) 시나리오 40건, 콘솔 오류 0건. 본 것: 빈 주문 내역, 장바구니의 주문하기, 주문서의 빈 배송지(세 칸 오류 · 첫 칸으로 초점), 접수 직후 `PENDING` 안내, `AWAITING_PAYMENT`로 넘어간 뒤 남은 시간이 줄어드는 것과 장바구니 배지가 비는 것, 주문 줄의 썸네일, 16자리가 아닌 카드, 끝자리 `0000` · `9999` 거절 뒤 다시 결제해 승인, 결제 내역 3건, 저장본에 카드 끝 네 자리만 남는 것, 배송 조회(`READY` → `SHIPPED`의 송장 번호 → `DELIVERED`), 재고 0 상품의 `REJECTED`와 그대로 남은 장바구니, 취소 확인 창(돌아가기 · 취소), 시한이 지난 주문(결제 칸이 사라짐)과 유예 뒤 만료, 주문 내역 10건 · "더 보기" 뒤 14건과 새 첫 주문으로 초점, 상태 필터(`?status=`) · 빈 필터 · 뒤로 가기, 없는 주문 번호, 390px 가로 넘침 없음(주문 상세 · 주문 내역 · 장바구니 · 주문서), 키보드만으로 장바구니 → 주문서 → 결제 → 주문 내역 필터 → 주문 상세의 배송 조회, 확인 창의 초점과 Esc.
  - 화면 (light): [주문서](04-order-flow/checkout-desktop.png) · [빈 배송지](04-order-flow/checkout-errors-desktop.png) · [재고 확인 중](04-order-flow/order-pending-desktop.png) · [결제 대기](04-order-flow/order-awaiting-desktop.png) · [결제 거절](04-order-flow/order-declined-desktop.png) · [결제 완료 · 배송 준비](04-order-flow/order-paid-desktop.png) · [배송 중](04-order-flow/order-shipped-desktop.png) · [주문 거절](04-order-flow/order-rejected-desktop.png) · [취소 확인](04-order-flow/order-cancel-confirm-desktop.png) · [취소](04-order-flow/order-cancelled-desktop.png) · [시한 지남](04-order-flow/order-overdue-desktop.png) · [만료](04-order-flow/order-expired-desktop.png) · [주문 내역](04-order-flow/orders-desktop.png) · [상태 필터](04-order-flow/orders-filter-desktop.png) · [장바구니](04-order-flow/cart-desktop.png)
  - 화면 (390px): [주문서](04-order-flow/checkout-mobile.png) · [결제 대기](04-order-flow/order-awaiting-mobile.png) · [배송 완료](04-order-flow/order-delivered-mobile.png) · [주문 내역](04-order-flow/orders-mobile.png)
  - 화면 (dark): [결제 대기](04-order-flow/order-awaiting-desktop-dark.png)
- **확인하지 못한 것**: 화면 낭독기(실제 읽기), Chrome 밖의 브라우저. 출고 · 배송 완료 · 시한 지남 · 만료 · 주문 14건은 화면으로 만들지 못해(관리자 화면은 단계 05, 시한은 30분) 저장본(`commerce-demo-state`)의 배송 상태 · 결제 시한 · 주문 행을 고친 뒤 다시 읽어 확인했다. 같은 전이는 `demo`의 `OrderTest` · `PaymentShipmentTest`가 로직으로 본다.
- **화면의 순서.** 장바구니 → 주문서(`/checkout`) → 주문 상세(`/orders/{orderId}`) → 주문 내역(`/orders`). 결제 화면을 따로 두지 않았다. 주문은 `PENDING`으로 접수되고 재고가 잡힌 뒤에야 결제할 수 있어(§8.2), 주문 상세가 접수 결과를 기다렸다가 같은 자리에서 결제 칸을 연다. 주문서를 낸 뒤에는 주소를 바꿔 끼워(`replaceState`) 뒤로 가기가 장바구니로 간다.
- **주문 상세가 다시 묻는 때.** `PENDING`이면 0.7초마다 다시 조회한다. `AWAITING_PAYMENT`이면 1초마다 남은 시간만 다시 그리고, 시한이 지난 뒤에는 5초마다 조회해 만료를 따라간다. 그 밖의 상태는 묻지 않고 "새로 고침" 버튼을 둔다 (출고 · 배송 완료는 관리자가 한다). 주문 내역은 `PENDING`인 줄만 다시 조회한다.
- **시한이 지났지만 아직 만료 전인 주문** (시한 ~ 시한 + 유예 5분, §8.3). 상태는 `AWAITING_PAYMENT` 그대로다. 결제 칸을 감추고 "결제 시한이 지나 결제할 수 없습니다"를 보인다. 취소 버튼은 남는다 (F001의 취소 조건은 상태뿐이다).
- **멱등 키.** 주문서는 배송지 내용마다 키 하나를 만든다. 같은 내용으로 다시 누르면 같은 키가 가고, 내용을 고치면 새 키가 간다 (같은 키에 다른 배송지는 422 `IDEMPOTENCY_KEY_REUSED`, §6). 결제는 카드 번호와 "응답을 받은 횟수"마다 키 하나다. 응답(승인 · 거절)을 받으면 다음 시도는 새 키라, 거절된 카드로 다시 결제해도 새 결제가 된다. 응답을 못 받은 재시도는 같은 키다. 키는 `crypto.randomUUID()`.
- **카드 번호.** 입력 칸의 상태에만 있고 응답을 받으면 지운다. 저장본 · 로그 · 주소에 남기지 않는다. 화면에는 끝 네 자리만 `•••• 1234`로 보인다. 브라우저 자동 완성은 껐다. 모의 PG의 거절 끝자리(§2)를 입력 칸 아래에 적어 뒀다.
- **주문 목록의 `cursor`** (M4-02의 가정을 고쳤다). `CommerceApi.orders`가 `OrderQuery(status, cursor)`를 받아 `OrderPage(items, nextCursor)`를 준다. 더미는 접수 시각 내림차순으로 10건씩 주고, `cursor`의 모양(`접수 시각~주문 번호`)과 10건은 더미의 사정이다.
- **상태 필터는 주소에 있다** (`?status=AWAITING_PAYMENT`). 뒤로 가기 · 새로 고침 · 주소 공유가 그대로 된다. "더 보기"로 이은 목록은 주소에 없어 새로 고치면 첫 페이지다 (상품 목록과 같다).
- **시각은 브라우저의 지역 시각**으로 보인다 (`2026.12.07 23:18`). 서버 값은 UTC다 (F001 §2).
- **F001에 없어 화면이 정한 것** (PR 본문에 질문으로 올렸다):
  - 주문 목록의 순서와 페이지 크기. §6은 `GET /api/orders?status=&cursor=`만 적었다. 더미는 접수 시각 내림차순 · 10건이고 `size`는 받지 않는다.
  - 배송지 세 값의 길이 · 형식. §2 · §3에 없다. 화면은 trim 뒤 비었는지만 보고 길이를 막지 않는다. 연락처 형식도 보지 않는다.
  - 거절된 주문의 모자란 상품. `inventory.reservation.rejected.v1`의 `shortages[]`는 주문 조회에 없다. 화면은 사유(`OUT_OF_STOCK` · `UNKNOWN_PRODUCT`)만 보여 주고 어느 상품인지는 알려 주지 못한다.
  - 늦은 승인(§8.3, 결제 `APPROVED`인데 주문 `CANCELLED`). 화면에 따로 표시가 없다. 취소 안내와 결제 내역의 "승인"이 나란히 보인다. 더미는 이 경우를 만들지 않는다.
- **만들지 않은 것**:
  - 배송지 저장 · 불러오기. F001에 주소록이 없다. 주문서는 매번 빈 칸이다.
  - 주문 줄을 골라 주문하기. 주문은 장바구니 전체다 (§2).
  - 결제 후 취소 · 환불 (M2).
  - 조회의 지연(§6) 다루기. 접수 직후의 `GET /api/orders/{orderId}`가 404일 수 있는 것은 단계 06에서 다룬다. 더미는 늦지 않는다.
