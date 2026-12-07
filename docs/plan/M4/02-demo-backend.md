# M4-02. 더미 백엔드: `DemoCommerceApi`가 F001 §2의 판매 규칙을 지킨다

> 근거: [F001 §2 · §3 · §5 · §6 · §8](../../design/F001-core-commerce-loop.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md). 선행: M4-01.
> 끝나면: `CommerceApi`가 F001 §6의 공개 · 관리자 API만큼 넓어지고, `DemoCommerceApi`가 시드 데이터 위에서 분류 → 상품 → 장바구니 → 주문 → 결제 → 배송을 규칙대로 돌리며 저장본을 남긴다.

## 단계

- [x] 1. `contract`: 유예 5분, 모의 PG의 거절 끝자리, 카드 끝자리 길이를 `CommerceRules`에 더한다 (Claude)
- [x] 2. `core`: 화면 모델을 넓히고, `CommerceApi`를 F001 §6의 공개 · 관리자 API만큼 넓힌다. 규칙의 순수 함수(`OrderAmounts` · `CartRules` · `PaymentWindow` · `CardNumber`) + 테스트 (Claude)
- [x] 3. `demo`: 상태(`DemoState`)와 저장본(`DemoStore`, kotlinx-serialization JSON → `KeyValueStore`) (Claude)
- [x] 4. `demo`: 분류 · 상품 · 재고 · 장바구니 · 주문 · 결제 · 배송의 순수 로직과 시드 데이터 (Claude)
- [x] 5. `demo`: `DemoCommerceApi`가 로직 · 저장본 · 시계를 묶는다. 규칙마다 테스트 (Claude)
- [x] 6. `web`: `Backend`가 저장본 · 시계 · 세션을 넘긴다. 상품 목록의 `<ds-grid>`를 행이 있는 상태로 확인한다 (Claude)
- [x] 7. `client/README.md`, M4 계획의 "화면 기준" (Claude)

## 확인 기준

- `client/`에서 `./gradlew allTests`와 `./gradlew :web:jsBrowserDistribution`이 통과한다.
- M4 DoD 둘째 항목의 규칙마다 `core` 또는 `demo`에 테스트가 있다.
- 개발 서버(`http://localhost:19630`)의 상품 목록이 시드 상품을 `<ds-grid>`의 행으로 그린다.

## 규칙과 테스트

| 규칙 (F001) | 순수 함수 | 테스트 |
|---|---|---|
| 장바구니 수량 1~99 · 20줄, 공개된 상품만 (§2 · §5.4) | `core` `CartRules` | `RuleTest` · `CartTest` |
| 줄 금액 · 상품 금액 · 배송비 · 결제 금액, 금액 상한 · 넘침 (§2) | `core` `OrderAmounts` · `ExactMath` | `RuleTest` · `OrderTest` |
| 재고가 모자라면 주문 전체 거절, 접수 뒤 바뀐 줄은 장바구니에 남는다 (§5.3 · §8.2) | `demo` `Reservation` | `DemoStoreTest` · `OrderTest` |
| 결제 시한 30분, 시한 + 유예 5분 뒤 만료 (§2 · §8.3) | `core` `PaymentWindow` | `RuleTest` · `OrderTest` · `PaymentShipmentTest` |
| 모의 PG(`0000` · `9999` 거절), 카드 16자리, 끝 네 자리만 저장, 승인은 주문에 하나 (§2 · §5.6) | `core` `CardNumber` · `demo` `MockPg` | `RuleTest` · `PaymentShipmentTest` |
| 결제 전 취소 (§8.3) | - | `OrderTest` |
| 멱등 키: 주문 · 결제 · 입고 (§6) | - | `OrderTest` · `PaymentShipmentTest` · `CatalogTest` |
| 분류 세 단계 · 이름 유일 · 아래에서 위로 비활성화, 활성 소분류에만 등록 · 공개 (§2 · §5.2) | - | `CatalogTest` |
| 재고 총량은 입고와 확정으로만 바뀐다 (§9-1), 출고 · 배송 완료 (§5.7) | - | `PaymentShipmentTest` |

## 기록

- **확인한 것** (2026-12-07, JDK 25, Windows):
  - `allTests`: 144건 통과 (`contract` 6 · `core` 20 · `demo` 46, 각각 jvm과 js).
  - `:web:jsBrowserDistribution`: 통과. `commerce-console.js` 약 854KB (01은 606KB. kotlinx-serialization과 더미 로직이 더해졌다).
  - 개발 서버 + 헤드리스 Chrome: 상품 목록의 `<ds-grid>`가 시드 상품을 행으로 그린다. 행을 누르면 상세(`/products/P0005`)로 가고 이름 · 가격 · 설명이 나온다. `localStorage`의 `commerce-demo-state`에 저장본이 남는다. 콘솔 오류 0건.
  - 화면: [행이 있는 상품 목록](02-demo-backend/products-grid-rows.png). 시드를 31개로 늘린 뒤 배포 번들로 다시 찍었다.
- **개발 빌드의 증분 캐시가 한 번 어긋났다.** 개발 서버가 떠 있는 동안 `:web:jsBrowserDistribution`을 돌린 뒤 개발 서버를 다시 띄우자 모듈 초기화에서 `toLowerCase is not a function`이 나고 화면이 비었다. 같은 소스의 배포 번들은 정상이었고 `./gradlew clean` 뒤에는 개발 서버도 정상이었다. 소스 문제가 아니라 Kotlin/JS 증분 컴파일 산출물이 어긋난 것으로 본다. 다시 보이면 `clean`부터 한다.
- **버전.** kotlinx-serialization 1.13.0. `demo`만 쓴다. `yarn.lock`은 바뀌지 않았다.
- **주문의 비동기는 시계로 흉내 낸다.** `placeOrder`는 `PENDING`을 돌려주고, 접수 시각 + 지연(기본 1.5초, 생성자 인자)이 지난 뒤의 첫 호출에서 재고를 잡아 `AWAITING_PAYMENT` 또는 `REJECTED`가 된다. 시한 + 유예가 지난 결제 대기 주문도 같은 자리에서 만료된다. 타이머는 없다. 모든 호출이 먼저 밀린 일을 시각 순으로 처리한다. 화면은 `PENDING`을 보고 다시 조회하면 된다 (단계 04).
- **결제 승인 뒤는 한 번에 끝난다.** 승인되면 같은 호출에서 주문 `PAID`, 재고 확정, 배송 `READY`가 된다. 출고 · 배송 완료도 주문 상태를 바로 바꾼다. 백엔드의 이벤트 지연과 §8.3의 "늦은 승인"은 흉내 내지 않는다.
- **회원은 이메일이다.** 더미 세션의 이메일을 `userId`로 쓴다. 로그인하지 않은 호출은 401이다. **관리자 호출은 로그인만 본다.** 역할 구분은 단계 05 · 06이다 (01의 기록 그대로).
- **F001에 코드 이름이 없는 오류는 `HTTP_<status>`로 던진다** (`ApiException.ofStatus`). 401, 공개되지 않은 상품 담기(404), 금액 상한 초과 · 넘침(422)이 그렇다. `contract`에는 넣지 않았다. 코드 이름이 생기면 `contract`에 더하고 더미를 고친다.
- **`core`의 화면 모델과 포트의 반환값은 가정이다.** F001 §6이 요지만 적은 것을 아래처럼 잡았다. 단계 06에서 서버에 맞춘다.
  - `PUT /api/carts/me/lines/{productId}`는 바뀐 장바구니를, 취소 · 출고 · 배송 완료 · 분류 · 상품 쓰기는 바뀐 대상을 돌려준다고 봤다.
  - `GET /api/payments?orderId=` · `GET /api/shipments?orderId=`는 목록이고, 주문이 없거나 남의 것이면 빈 목록이라고 봤다.
  - `GET /api/orders`의 `cursor`는 넣지 않았다. 더미는 전부를 접수 시각 내림차순으로 돌려준다.
  - 시각은 epoch millis(`…Millis`)다.
- **더미가 정한 것 (F001이 적지 않은 순서 · 경우)**:
  - 이미 공개된 상품의 공개는 그대로 200이다 (분류 비활성화가 그런 것처럼).
  - 상위 분류 · 상품의 분류를 볼 때 "없다 → 비활성 → 깊이" 순으로 본다 (§5.2 표의 문장 순서).
  - 형식이 틀린 ID · 빈 이름 · 0 이하 가격 · 수량 · 빈 배송지 · 빈 송장 번호 · 16자리가 아닌 카드 · 빈 멱등 키는 400 `INVALID_REQUEST`다.
  - 결제는 카드 형식 → 멱등 키 → 주문 순으로 본다. 재고가 잡히지 않은 주문(`PENDING` · `REJECTED`)의 결제는 결제 대상이 없으므로 404 `ORDER_NOT_FOUND`다.
- **넣지 않은 것**: 재고 원장(`stock_event`) · `order_event` · `shipment_event`. 더미는 지금 값만 가진다. 총량 불변식은 테스트(`stockTotalChangesOnlyByReceiptAndCommit`)로만 본다.
- **저장본은 한 탭 기준이다.** 상태는 시작할 때 한 번 읽고 바뀔 때마다 통째로 쓴다. 두 탭을 함께 쓰면 나중에 쓴 탭이 덮는다. 읽을 수 없거나 `version`이 다른 저장본은 버리고 시드로 시작한다. `DemoCommerceApi.reset()`(`Backend.resetDemo()`)이 시드로 되돌린다. 부르는 화면은 아직 없다.
- **시드.** 분류 22개(대 4 · 중 7 · 소 11, 그중 "시즌 기획" 가지 셋은 비활성), 상품 32개(공개 31 · 등록만 1). 가격은 9,800원~198,000원으로 무료 배송 기준 양쪽에 걸친다. 재고 0인 상품(P0004), 재고 3인 상품(P0013), 비활성 분류에 남은 공개 상품(P0017)을 넣어 거절 · 품절 · 분류 규칙을 화면에서 볼 수 있다. 시드도 관리자 로직(분류 생성 → 상품 등록 → 공개 → 입고)을 거쳐 만든다.
- **화면 기준이 정해졌다** (이 단계 중, 사용자): 구매자 화면의 레퍼런스는 지마켓, 스타일은 디자인 시스템 토큰. [M4 계획 "화면 기준"](../M4-console.md)에 적었다. ADR-0011의 "거래소 화면(바이낸스 웹)을 참고" 문장과 어긋난다. ADR은 고치지 않았고 단계 03 전에 정할 일로 계획에 올렸다.
- **단계 05 전에 F001에서 정할 것** (더미에 넣지 않았다):
  - 관리자의 상품 목록. `GET /api/products`는 `PUBLISHED`만 준다. 등록만 한(`DRAFT`) 상품을 다시 찾아 공개할 조회가 F001 §6에 없다.
  - 관리자의 배송 목록. 출고 · 배송 완료는 `shipmentId`가 필요한데, `GET /api/shipments?orderId=`는 회원이 자기 주문으로만 본다. 관리자가 `READY` 배송을 찾을 조회가 없다.
