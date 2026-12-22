# M4-20. 구매 흐름: 공통 부품 연결과 화면 문구 옮기기

> 근거: [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [client/README.md](../../../client/README.md) "공통 부품 쓰는 법" · "규칙" · [M4-15](15-ui-foundation-a11y.md) · [M4-17](17-purchase-flow-polish.md) "1번 머지 뒤 연결할 자리". 선행: M4-15 · M4-17.
> 끝나면: 구매 흐름의 화면(로그인 · 장바구니 · 주문서 · 주문 내역 · 주문 상세)이 M4-15의 공통 부품(`Button(busy)` · `onRetry` · `rememberSubmitState`)을 쓰고, 이 화면들의 코드에 한글 문구가 직접 적혀 있지 않다. 새 기능은 없고 문구의 글자도 바뀌지 않는다.

M4-15~18 뒤의 후속 셋(탐색 · 셸, 구매 흐름, 관리자) 가운데 구매 흐름 몫이다. 셋이 worktree 셋에서 함께 돌았다. 이 단계가 가진 파일은 `feature/cart/` · `feature/checkout/` · `feature/order/` · `feature/auth/`, `feature/common/`의 `QuantityStepper` · `OrderLineRow` · `ShipmentStatusBadge`, `core`의 `OrderText` · `PaymentText` · `CheckoutText` · `ShipmentText` · `SalesText` · `AuthText`와 새 `CartText`다.

## 단계

- [x] 1. 공통 부품 연결: `busy` · `onRetry` · `rememberSubmitState` (Claude)
- [x] 2. 화면 문구를 `core`의 `text`로 (Claude)
- [x] 3. 확인과 이 문서 (Claude)

## 확인 기준

- `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과한다.
- 이 단계가 가진 화면 파일에서 `[가-힣]`을 찾으면 아무것도 나오지 않는다.
- 산출물을 띄워 로그인 → 담기 → 주문 → 거절 → 승인 → 주문 내역을 돌았을 때 문구가 전과 같고 콘솔 오류가 없다.

## 한 것

### 연결

1. **제출 뼈대.** 로그인(`LoginPage`) · 주문서(`CheckoutForm`) · 결제(`PayBox`)가 `rememberSubmitState`를 쓴다. 주문서는 M4-17대로 제출 시점의 값으로 판정한다.
2. **결제 버튼.** `Button(busy = form.busy)`. 결제 요청은 전처럼 `OrderDetailState.act`로 가고(`act`가 `Job`을 돌려준다) 폼은 그 끝을 기다린다. 제 요청일 때만 `busy`이고 남의 요청(취소 · 새로 고침) 중에는 꺼진다. 요청이 실패했을 때 카드 칸으로 초점을 옮기던 줄을 지웠다. 버튼이 `disabled`가 되지 않아 초점이 남기 때문이다. 거절됐을 때 카드 칸으로, 승인됐을 때 안내 카드 제목으로 옮기는 것은 그대로다.
3. **「주문 취소」.** `Button(busy = cancelling)`. 확인 창이 떠 있는 동안에는 `busy`가 아니어서, 창을 닫으면 초점이 취소 버튼으로 돌아온다. 취소가 끝나면 안내 카드 제목으로 간다.
4. **「더 보기」(주문 내역)와 「로그인」** 도 요청 중에 `busy`다.
5. **「다시 시도」.** 장바구니(`CartState.retry`) · 주문서(`rememberRetry`) · 주문 상세(`OrderDetailState.retry`) · 주문 내역(`rememberRetry`)의 `LoadView` · `ListLoadView`에 `onRetry`를 이었다.

### 문구

화면 코드의 한글 리터럴을 전부 `core`의 `text`로 옮겼다. 글자는 바꾸지 않았다.

- `AuthText`: 로그인 화면의 제목 · 안내 · 「이메일」 · 「로그인」.
- `CartText`(새로 뒀다): 장바구니의 제목 · 불러오는 중 · 「담은 상품」 · 「주문하기」 · 「쇼핑 계속하기」 · 「장바구니 보기」 · 「장바구니로 돌아가기」, 줄의 수량 · 빼기 버튼 이름(`quantityLabel` · `removeLabel`).
- `CheckoutText`: 주문서의 제목 · 불러오는 중 · 「배송지」.
- `OrderText`: 주문 내역 · 주문 상세의 제목 · 안내 · 불러오는 중 · 좁히기 이름 · 「더 보기」 · 「새로 고침」 · 「주문 진행」 · 「주문 상품」 · 「주문 정보」 · 「주문 번호」, `placedAt`("… 주문").
- `PaymentText`: 「결제」 · 「카드 결제」 · 「카드 번호」 · 「결제 시한」 · 「결제 내역」 · 「결제하기」.
- `ShipmentText`: 「배송 조회」 · 「배송 진행」 · 「송장 번호」.
- `SalesText`: 「결제 금액」 · 「상품 보러 가기」 · 「수량 줄이기」 · 「수량 늘리기」.
- 주문 상세 · 배송 조회의 「받는 사람」 · 「연락처」 · 「주소」는 새로 두지 않고 주문서가 쓰던 `CheckoutText.label(AddressField)`를 쓴다.

## 하지 않은 것

- **주문서의 주문 버튼을 `Button`으로 되돌리기.** `ui/Button`에 `aria-describedby`를 줄 인자가 없다(`ariaLabel`과 `busy`뿐이다). 버튼 요소를 직접 쓴 채로 두고 `aria-busy` · `aria-disabled`와 스피너만 `Button`과 같게 맞췄다. `Button`이 설명을 잇는 인자를 받게 되면 되돌린다.
- **장바구니 빼기의 「되돌리기」.** `toast`의 동작 인자(`ToastAction`)는 M4-19가 더했다. 이 단계의 범위가 아니어서 붙이지 않았다. 다시 담으면 줄의 순서가 바뀔 수 있어 그때 정한다.
- **금액 세 줄의 라벨.** `ui/AmountRow.kt`의 것이고 M4-19가 `UiText`로 옮겼다.
- **`client/README.md` · `docs/plan/M4-console.md`.** M4-19의 세션만 고친다. 반영할 것: 단계 표에 M4-20, "문구"에 `CartText`.

## 남긴 것 · 겹치는 낱말

- 한글이 아니라 남긴 글자: 줄의 "단가 × 수량"(`CartLineRow` · `OrderLineRow`), 결제 내역의 "상태 · 사유"를 잇는 가운뎃점(`PaymentsCard`), 카드 번호 칸의 placeholder `0000 0000 0000 0000`(`PayBox`).
- 다른 세션의 `text` 파일 · 화면과 겹치는 낱말(합치는 것은 뒤에 한다):
  - 「로그인」: `AuthText.TITLE` · `AuthText.SUBMIT`, `ShellText.LOGIN`.
  - 「더 보기」: `OrderText.MORE`, `UiText.MORE`, `AdminText.MORE`.
  - 「다시 시도」: `ErrorText.RETRY`, `AdminText.RETRY`.
  - 「전체」: `OrderText.ALL`, `AdminText.ALL`, `SupportText.FAQ_ALL`.
  - 「이메일」: `AuthText.EMAIL`, `SupportText.CONTACT_EMAIL`.
  - 「장바구니 보기」: `CartText.VIEW`, `ShopText.VIEW_CART`.
  - 「받는 사람」 · 「연락처」 · 「주소」 · 「송장 번호」: `CheckoutText.label` · `ShipmentText.TRACKING_NO`, `feature/admin/shipment`의 `ShipForm` · `ShipmentGrid`.
  - 「결제 금액」: `SalesText.TOTAL_AMOUNT`(요약 카드의 제목 · 이름), `UiText.TOTAL_AMOUNT`(금액 줄의 라벨).
- 한 파일 안에서 글자가 같은 것: `AuthText.TITLE`과 `AuthText.SUBMIT`(둘 다 "로그인", 제목과 버튼), `OrderText.CANCEL_TITLE`과 `OrderText.CANCEL_CONFIRM`(M4-17부터).

## 검증

2026-12-22, `client/`에서 JDK 25로 돌렸다.

- `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution` 통과. M4-19가 들어간 master를 합친 뒤 다시 돌려 통과했다.
- 이 단계가 가진 화면 파일에서 `[가-힣]` 0건.
- 산출물(master를 합치기 전)을 정적 서버(임의 포트)로 띄워 헤드리스 Chrome(CDP, 임의 포트)에서 돌았다. 콘솔 오류 0.
  - 로그인: 제목 · 안내 · 「이메일」 · 「로그인」. 로그인하면 메인으로 간다.
  - 장바구니: 빈 상태의 「상품 보러 가기」. 한 줄 담은 뒤 「담은 상품」 · 금액 세 줄 · 「주문하기」 · 「쇼핑 계속하기」, 버튼 이름 "… 수량" · 「수량 줄이기」 · 「수량 늘리기」 · "… 빼기", 요약의 이름 「결제 금액」.
  - 주문서: 「배송지」 · 세 칸의 라벨 · 「주문 상품」 · 「장바구니로 돌아가기」. 세 칸을 넣고 내면 주문 상세로 간다.
  - 주문 상세: 「주문 내역」 뒤로 가기 · 「주문 상세」 · "… 주문" · 「새로 고침」 · 「주문 정보」의 네 줄 · 「결제 시한」 · 「카드 번호」, 이름 「주문 진행」 · 「결제」 · 「카드 결제」. 끝자리 `0000` → 거절 사유와 「결제 내역」. 다른 카드 → 결제 완료, 「배송 조회」 · 「송장 번호」.
  - 주문 내역: 제목 · 안내 · 좁히기 이름 · 「주문 상세」.
- 돌리지 않은 것: `:contract` · `:demo`의 테스트(바꾸지 않았다), 루트 빌드와 서버 테스트.
- 보지 못한 것: `busy` 중인 버튼의 모습(더미가 즉시 답한다), 실패 상자의 「다시 시도」(더미가 실패하지 않는다), 취소 확인 창의 초점 복귀(이번에는 코드로만 확인했다. M4-17의 확인 뒤로 그 줄은 바뀌지 않았다), 주문 내역의 「결제하기」 · 「더 보기」, 배송 진행의 이름, 768px 이하, dark 테마, gateway 모드.
