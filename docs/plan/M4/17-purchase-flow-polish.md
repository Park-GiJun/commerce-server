# M4-17. 구매 흐름 다듬기: 담기에서 배송 조회까지

> 근거: [F001 §2 · §5.5 · §8.3](../../design/F001-core-commerce-loop.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [client/README.md](../../../client/README.md) "규칙" · [M4 "화면 기준"](../M4-console.md). 선행: M4-03 · M4-04.
> 끝나면: 장바구니 · 주문서 · 주문 상세 · 주문 내역 · 로그인이 연타 · 느린 응답 · 시한 경과 · 키보드 초점에서 어긋나지 않는다. 판매 규칙의 값과 기능 범위는 그대로다.

콘솔 개선을 네 세션(공통 · 구매자 탐색 · 구매 흐름 · 관리자)으로 나눈 것 가운데 셋째다. 감사가 master `ad9046d`의 코드를 읽어 뽑은 항목을 코드와 대조해 고쳤다.

## 범위

- `web`의 `feature/cart` · `feature/checkout` · `feature/order` · `feature/auth`, `feature/common/QuantityStepper`, `ui/AmountRow`
- `core`의 주문 · 결제 · 장바구니 규칙(`OrderRules` · `PaymentWindow` · `CartRules` · `OrderAmounts` · `SettlingWait`)과 문구(`OrderText` · `PaymentText` · `ShipmentText` · `SalesText` · `AuthText`)
- `styles.css`의 장바구니 · 주문서 · 주문 · 결제 규칙 (`@media`는 건드리지 않았다)

## 단계

- [x] 1. `core`: 판정과 문구, 테스트 `PurchaseFlowTest` (Claude)
- [x] 2. 장바구니 · 주문서 · 로그인 (Claude)
- [x] 3. 주문 상세 · 주문 내역 (Claude)
- [x] 4. 확인과 이 기록 (Claude)

## 한 것

감사 항목의 번호를 따른다.

1. **결제 중에는 취소가 눌리지 않는다.** 결제 요청이 `OrderDetailState.act`로 간다. 결제 · 취소 · 새로 고침이 바쁨 상태 하나를 나눠 쓴다.
2. **`PENDING`을 오래 기다리면 간격을 늘리고 안내를 바꾼다.** `SettlingWait`: 기다린 시간이 10초를 넘으면 조회 간격이 0.8초에서 5초가 되고 안내가 "재고 확인이 생각보다 오래 걸립니다 … 주문 내역에서 다시 확인할 수 있습니다"가 된다. 주문 상세와 주문 내역이 같은 판정을 쓴다. 기다린 시간은 그 화면이 지켜보기 시작한 때부터 브라우저 시계로 센다(서버 시각과 견주지 않는다). 조회를 멈추지는 않는다: F001 §5.5가 `PENDING`에 타임아웃을 두지 않았다.
3. **장바구니 수량은 화면에 먼저 반영하고 마지막 값 하나로 보낸다.** `CartState`가 줄마다 바꾸려는 수량을 쥔다. 누른 뒤 0.3초 동안 더 누르면 모아서 한 번 보내고, 보내는 사이에 또 바뀌면 끝난 뒤 한 번 더 보낸다. 실패하면 그 줄을 서버 값으로 되돌리고 토스트로 알린다. 수량 조절의 글자는 값이 되돌아오면 함께 맞는다. 처리 중인 줄에 `aria-busy`가 붙는다. 요청은 한 번에 하나씩 나간다(늦게 온 옛 응답이 새 값을 덮지 않게).
4. **`QuantityStepper`에 `onInvalid`를 더했다.** 입력이 무효인지 바뀔 때마다 부른다. 기본값이 있어 기존 호출부는 그대로다.
5. **배지와 안내 카드가 같은 판정을 쓴다.** `OrderRules.phase`가 주문을 아홉 국면(`OrderPhase`)으로 가르고 톤(`OrderTone`)은 국면이 정한다. 배지가 "결제 시한 지남" · "주문 취소" · "주문 만료"를 가른다. 취소 · 만료는 중립 톤, 결제 완료 · 배송 중은 배지와 안내 카드 모두 brand 톤이다(안내 카드는 success였다). `.order-note.is-neutral` · `.is-brand` 규칙을 만들었다. 주문 내역의 필터 칩은 서버 상태(`OrderStatus`) 그대로다.
6. **결제 뒤의 초점.** 승인되면 안내 카드의 제목으로, 거절되면 카드 번호 칸으로 간다. 입력하던 중에 시한이 지나면 결제 상자가 사라지지 않고 꺼진 채 남는다(칸은 읽기 전용, 버튼은 꺼짐, 칸이 시한 안내를 `aria-describedby`로 가리킨다). 시한이 지난 주문을 새로 열면 전처럼 결제 상자가 없다.
7. **취소 확인 창을 닫으면 초점이 취소 버튼으로 돌아온다.** `act`가 확인을 받은 뒤에 바쁨을 켠다. 취소가 끝나면 안내 카드의 제목으로 간다.
8. **결제 시한.** 남은 시간이 5분 이하면 danger 톤이다(`PaymentWindow.isUrgent`). 주문 내역은 결제 대기 주문이 있는 동안 시계가 1초마다 흐르고 "N분 안에 결제해 주세요"를 적는다. 시한이 지나면 「결제하기」가 빠지고, 시한 + 유예가 지나면 그 주문을 다시 조회해 "주문 만료"로 바뀐다.
9. **새로 고침 실패가 사유를 말한다.** `refresh()`가 `Load`를 돌려주고 화면이 그 문구를 띄운다.
10. **무료 배송 안내.** 배송비가 있을 때만 info 톤 블록과 진행 막대로 보이고 무료면 숨는다. 장바구니와 주문서가 같은 것을 쓴다. 기준 금액은 `CommerceRules.FREE_SHIPPING_THRESHOLD`다.
11. **장바구니 빼기.** 마지막 줄을 빼면 빈 상태의 「상품 보러 가기」로 초점이 간다(그 버튼을 링크로 바꿔 id를 줬다). 뺀 뒤 장바구니를 다시 조회하지 않고 가진 값에서 그 줄을 지운다(왕복 한 번).
12. **시한 지난 주문의 취소는 그대로 둔다.** F001 §8.3이 "회원 취소는 `AWAITING_PAYMENT`에서만 된다"고 상태만으로 정했다. 유예 중에도 취소할 수 있으므로 버튼을 숨기지 않고, 시한 지난 안내에 "바로 풀려면 주문을 취소해 주세요"를 더했다.
13. **중복 조각.** 금액 세 줄을 `AmountSummary`(`ui/AmountRow.kt`)로 묶었다. 배송지 · 로그인 · 카드 번호 칸을 `FormField` · `FormError`로 옮겼다. `getElementById(...).focus()` 다섯 곳을 `focusById` · `focusSoon`으로 바꿨다. 주문 버튼이 오류 자리(`checkout-submit-error`)를 `aria-describedby`로 가리킨다.
14. **로그인 화면에 들어오면 이메일 칸에 초점.** 이메일 오류 · 취소 확인 창 · 배송 준비 · 주문 내역의 빈 목록과 끝 · 장바구니에서 뺌 문구를 `core`의 `text`로 옮겼다(`AuthText`를 새로 뒀다).

감사에 없던 것 하나: **주문서와 로그인이 제출 시점의 값으로 판정한다.** 제출 핸들러가 직전에 그린 화면의 값을 쥐고 있어, 마지막 글자를 넣고 곧바로 Enter를 치면 옛 값으로 "주소를 입력해 주세요"가 났다(화면 확인 중에 발견). 멱등 키도 보낸 배송지에 맞춰 고른다.

## 하지 않은 것

- **「되돌리기」(11).** 디자인 시스템의 토스트는 동작 버튼을 받지만 `ui/DsElements.kt`의 `toast`에 그 인자가 없다(1번 세션의 파일). 인자가 생기면 뺀 줄을 같은 수량으로 다시 담는 동작을 붙일 수 있다. 다시 담으면 줄의 순서가 바뀔 수 있어 그때 정한다.
- **제출 중 버튼의 진행 표시(15).** 아래 "1번 머지 뒤 연결할 자리".
- **`client/README.md`.** 여러 세션이 함께 고치는 파일이라 건드리지 않았다. 반영할 것: "구조"의 `feature/cart` 조각에 `CartState`, `ui`의 `AmountRow`(`AmountSummary`), "모듈"의 `core` 규칙에 `SettlingWait`, 문구에 `AuthText`, "화면" 아래 주문 상세 설명에 "`PENDING`이 10초를 넘으면 조회 간격을 늘린다".
- **`PENDING`의 느린 안내를 화면에서 보지 못했다.** 더미는 시계가 흐르면 1.5초 뒤에 재고를 잡아, 시계를 멈추지 않고는 `PENDING`에 머물게 할 수 없다. 판정과 문구는 `PurchaseFlowTest`가 본다.
- 결제 후 취소 · 환불, 쿠폰, 옵션. 판매 규칙의 값은 바꾸지 않았다.

## 틀린 지적 · 고치며 달라진 것

- 수량 조절의 글자를 따로 되돌릴 필요는 없었다(3). `remember(value)`가 값이 바뀌면 글자를 다시 맞추고, 실패하면 화면의 값이 바꾸려던 값에서 서버 값으로 돌아오므로 글자도 따라온다.
- 「주문하기」(주문서)는 `ui/Button` 대신 버튼 요소를 직접 썼다. `Button`에 `aria-describedby`를 줄 인자가 없다.

## 1번 머지 뒤 연결할 자리

- `feature/checkout/CheckoutSummary.kt`의 주문 버튼: `Button`에 `busy`와 설명을 잇는 인자가 생기면 직접 쓴 버튼을 `Button(busy = busy, …)`로 되돌린다. 인자가 `busy`뿐이면 직접 쓴 버튼에 `aria-busy` · `aria-disabled`를 붙인다.
- `feature/order/PayBox.kt`의 결제 버튼: `enabled = open && !state.busy`를 `busy = state.busy`로 바꾼다. 그러면 버튼이 `disabled`가 되지 않아, 결제가 실패했을 때 초점을 카드 칸으로 옮기는 줄(`focusById(CARD_ID)`)이 없어도 된다.
- `feature/order/OrderSide.kt`의 「주문 취소」: 같은 `busy`.
- `feature/cart/CartPage.kt` · `feature/checkout/CheckoutPage.kt` · `feature/order/OrderDetailPage.kt`의 `LoadView`: `onRetry`가 생기면 `CartState.load` · 다시 불러오기 · `OrderDetailState.load`를 잇는다.
- `feature/auth/LoginPage.kt`의 `Router.leaveLogin()`: 로그인 뒤 `replace` 복귀는 `Router` 안에서 바뀌므로 화면은 고칠 것이 없다.

## 검증

2026-12-20, `client/`에서 JDK 25로 돌렸다.

- `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution` 통과. 새 테스트 `PurchaseFlowTest` 10건이 jvm · js 둘 다로 돈다.
- 산출물을 정적 서버로 띄워 헤드리스 Chrome(CDP)에서 키보드(Tab 대신 초점 지정 + Enter · Esc · 글자 입력)로 돌았다. 30가지를 봤고 모두 맞았으며 콘솔 오류는 0이다.
  - 로그인: 들어오면 이메일 칸에 초점, 빈 값으로 내면 오류가 칸에 이어진다.
  - 장바구니: 「수량 늘리기」를 Enter로 다섯 번 → 화면이 곧바로 6, 그 줄에 `aria-busy`, 저장은 한 번, 다시 열어도 6. 줄을 빼면 목록 제목으로, 마지막 줄을 빼면 빈 상태의 버튼으로 초점. 무료 배송인 장바구니에는 안내가 없다.
  - 주문서: 주문 버튼의 `aria-describedby`가 오류 자리를 가리킨다. 세 칸을 넣고 Enter → 주문 상세.
  - 결제: 빈 카드 번호 → 오류가 칸에 이어진다. 끝자리 `0000` → 사유가 적히고 카드 칸에 초점. 다른 카드 → 승인, 안내 카드 제목에 초점, 결제 상자와 취소 버튼이 빠진다.
  - 취소: Enter → 확인 창, Esc → 초점이 취소 버튼으로 돌아오고 버튼이 살아 있다. 다시 Enter → 확인 → 안내 카드 제목에 초점, 배지 "주문 취소", 안내 카드 중립 톤.
  - 시한(브라우저 시계를 밀었다): 26분 뒤 남은 시간이 danger 톤. 카드 번호를 넣던 중 31분 뒤 → 결제 상자가 꺼진 채 남고 초점이 카드 칸에 남는다. 주문 내역의 배지가 "결제 시한 지남"이고 「결제하기」가 없다. 36분 뒤 → 주문 내역이 스스로 "주문 만료"로 바뀐다.
- 돌리지 않은 것: `:contract` · `:demo`의 테스트(바꾸지 않았다), 루트 빌드와 서버 테스트, 관리자 화면.
- 보지 못한 것: 화면 읽기 프로그램으로 듣기, 768px 이하, dark 테마, 스크린샷, gateway 모드, 배송비가 있는 장바구니 · 주문서의 무료 배송 안내 블록(확인한 장바구니는 무료 배송이었다), 수량 변경이 실패했을 때 되돌아오는 모습(더미가 실패하지 않는다), 결제 중 취소 버튼이 꺼진 순간(더미가 즉시 답한다).
