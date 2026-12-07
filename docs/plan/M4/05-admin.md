# M4-05. 관리자 화면: 분류 · 상품 · 재고 · 배송

> 근거: [F001 §2 · §3 · §5.2 · §5.5 · §5.7 · §6 · §8.3](../../design/F001-core-commerce-loop.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [ADR-0004](../../adr/0004-jwt-es256-gateway-verification.md) · [M4 "화면 기준"](../M4-console.md). 선행: M4-02 (화면으로 끝까지 보는 데는 M4-04).
> 끝나면: 관리자가 분류를 만들고 · 이름을 바꾸고 · 비활성화하고, 상품을 등록해 공개하고, 입고하고 재고를 보고, 배송을 출고하고 배송 완료로 바꾼다. 관리자가 출고한 배송을 구매자가 배송 조회에서 본다. 더미 백엔드 위에서 돈다.

## 단계

- [x] 1. F001: 주문 찾기(`size` · 순서), 모자란 상품(`shortages[]`), 관리자 목록 둘, 배송지 값 규칙, 늦은 승인 안내 (Claude, 문서 커밋을 따로 둔다)
- [x] 2. `contract`: 페이지 크기 상수를 목록 공통으로(`PAGE_SIZE_*` · `isPageSize`), 배송지 규칙(`isRecipientName` · `isRecipientPhone` · `isAddress`), `isShipmentId`, `AdminApiPaths.SHIPMENTS` (Claude)
- [x] 3. `core`: 주문 목록의 `size`, 주문 상세의 `shortages`, `AddressRules.problems`, 늦은 승인(`OrderRules.isLateApproval` · `PaymentText.lateApproval`), 세션의 역할(`SessionStore.role`), 라우트 `/admin/{categories|products|inventory|shipments}`, 관리자 목록 주소의 `status`(`AdminProductParams` · `AdminShipmentParams`), 규칙(`CategoryRules` · `ProductRules` · `StockRules` · `ShipmentRules`), 문구(`AdminText`) + 테스트 (Claude)
- [x] 4. `demo`: 주문 목록의 페이지 크기, 거절된 주문의 `shortages` 저장, 배송지 검증, 관리자 목록 둘(`adminProductPage` · `adminShipmentPage`), 관리자 호출의 403(`DemoAccounts`) + 테스트 (Claude)
- [x] 5. `web`: 주문서의 배송지 검증, 주문 상세의 모자란 상품 · 늦은 승인 안내, 관리자 메뉴의 역할 구분, 관리자 화면 넷 (Claude)
- [x] 6. `client/README.md`, 확인과 스크린샷 (Claude)

## 확인 기준

- `client/`에서 `./gradlew clean allTests :web:jsBrowserDistribution`이 통과한다.
- 개발 서버(`http://localhost:19630`) + 헤드리스 Chrome으로 데스크톱(1440px) · 390px에서 분류 생성 · 이름 변경 · 비활성화 → 상품 등록 · 공개 → 입고 → (구매자) 주문 · 결제 → 출고 → (구매자) 배송 조회 → 배송 완료가 돌고 콘솔 오류가 없다.
- 회원에게는 관리자 메뉴가 보이지 않고, 주소로 들어가도 화면이 열리지 않는다.
- 768px 이하에서 가로로 넘치지 않고, 키보드만으로 표의 할 일을 고른다.

## 규칙과 테스트

| 규칙 (F001) | 순수 함수 | 테스트 |
|---|---|---|
| 목록의 `size`는 1~50, 기본 20 (§5.2 · §5.5 · §5.7) | `contract` `CommerceRules.isPageSize` · `PAGE_SIZE_DEFAULT` | `ContractTest` · `OrderTest` · `CatalogTest` |
| 배송지: 받는 사람 1~50자, 주소 1~200자, 연락처는 숫자와 하이픈 9~13자 (§2 · §3) | `contract` `isRecipientName` · `isRecipientPhone` · `isAddress`, `core` `AddressRules.problems` | `ContractTest` · `OrderFlowTest` · `OrderTest` |
| 주문 목록은 접수 시각 내림차순, `size`만큼 주고 `cursor`로 잇는다 (§5.5 "주문 찾기") | `demo` `orderPage` | `OrderTest` |
| 거절된 주문은 모자란 상품을 남기고, 주문 상세만 싣는다 (§5.5 "모자란 상품") | `demo` `placeOrder` · `settle`, `core` `OrderText.shortage` | `OrderTest` · `DemoStoreTest` · `OrderFlowTest` |
| 늦은 승인: 취소 · 만료된 주문에 승인된 결제가 있으면 안내한다 (§8.3 "화면") | `core` `OrderRules.isLateApproval` · `PaymentText.lateApproval` | `OrderFlowTest` |
| 관리자의 상품 목록: 공개 전을 포함해 등록 내림차순, `status`로 좁힌다 (§5.2 · §6) | `demo` `adminProductPage`, `core` `AdminProductParams` | `CatalogTest` · `AdminTest` |
| 관리자의 배송 목록: 모든 회원의 배송을 생성 내림차순, `status`로 좁힌다 (§5.7 · §6) | `demo` `adminShipmentPage`, `core` `AdminShipmentParams` | `PaymentShipmentTest` · `AdminTest` |
| 관리자 API는 `ADMIN`만 부른다. 아니면 403 (§6, ADR-0004) | `demo` `DemoAccounts.roleOf` · `DemoCommerceApi`, `core` `MenuItem.isVisibleTo` · `Route.requiresAdmin` | `CatalogTest` · `AdminTest` · `StoresTest` |
| 분류는 세 단계까지. 비활성 분류는 하위를 만들거나 이름을 바꾸지 못한다 (§2 · §5.2) | `core` `CategoryRules` | `AdminTest` · `CatalogTest` |
| 상품은 활성 소분류에 이름 · 0보다 큰 가격으로 등록한다. 공개는 `DRAFT`에서만 (§2 · §5.2) | `core` `ProductRules` · `ProductForm` · `CategoryTree.activeLeaves` | `AdminTest` · `CatalogTest` |
| 입고 수량은 1 이상의 정수 (§5.3) | `core` `StockRules.receiptQuantity` | `AdminTest` · `DemoStoreTest` |
| 출고는 `READY`에서 송장 번호와 함께, 배송 완료는 `SHIPPED`에서 (§5.7) | `core` `ShipmentRules` | `AdminTest` · `PaymentShipmentTest` |

## 기록

- **확인한 것** (2026-12-08, JDK 25, Windows):
  - `clean allTests`: 244건 통과 (`contract` 11 · `core` 49 · `demo` 62, 각각 jvm과 js).
  - `:web:jsBrowserDistribution`: 통과. `commerce-console.js` 약 1.21MiB (04는 1.08MiB).
  - 개발 서버 + 헤드리스 Chrome(CDP) 시나리오 59건, 콘솔 오류 0건. 본 것: 로그인 전 `/admin`(로그인으로), 회원의 메뉴에 관리자가 없는 것과 주소로 들어갔을 때의 안내, 관리자 로그인 뒤 메뉴, 분류의 빈 이름 오류와 초점, 대 · 중 · 소분류 생성(표의 "중분류 만들기"가 상위 분류를 잡고 이름 칸으로 초점), 만든 분류가 상단 분류 메뉴에 나오는 것, 이름 변경, 비활성화 확인 창(돌아가기 · 비활성화)과 그 뒤 메뉴에서 빠지는 것, 상품 목록 20건 · "더 보기" 뒤 32건, 빈 상품 폼의 오류 셋과 틀린 이미지 주소, 소분류 선택지(비활성 · 상위 분류 없음), 숫자만 받는 가격 칸, 등록한 상품이 공개 전으로 맨 위에 오는 것, 필터(`?status=DRAFT`) · 뒤로 가기, 공개 확인 창과 공개 뒤 구매자 목록, 공개한 상품의 재고 0, 입고의 빈 값 · 0 오류, 입고 3 → 2(가용 5), 구매자의 주문 · 결제 뒤 가용 3 · 예약 0, 관리자 배송 목록에 다른 회원의 배송, 필터(`?status=READY`), 빈 송장 번호 오류, 출고 → 구매자 배송 조회의 배송 중 · 송장 번호 → 배송 완료 확인 창 → 구매자 배송 조회의 배송 완료, 주문서의 연락처 형식 오류, 재고보다 많이 주문한 주문 상세의 모자란 상품(요청 5 · 남은 3)과 주문 내역에는 없는 것, 늦은 승인 안내, 390px 가로 넘침 없음(관리자 넷 · 거절 주문 · 늦은 승인), Tab으로 표의 "입고"에 닿아 Enter → 수량 → Enter로 입고, 확인 창의 Esc.
  - 화면 (light): [로그인](05-admin/login-desktop.png) · [회원이 연 관리자 주소](05-admin/admin-forbidden-desktop.png) · [분류](05-admin/admin-categories-desktop.png) · [분류 이름 오류](05-admin/admin-categories-error-desktop.png) · [이름 변경](05-admin/admin-categories-rename-desktop.png) · [비활성화 확인](05-admin/admin-categories-deactivate-confirm-desktop.png) · [상품](05-admin/admin-products-desktop.png) · [상품 폼 오류](05-admin/admin-products-error-desktop.png) · [공개 전 필터](05-admin/admin-products-draft-desktop.png) · [공개 확인](05-admin/admin-products-publish-confirm-desktop.png) · [재고](05-admin/admin-inventory-desktop.png) · [입고](05-admin/admin-inventory-receive-desktop.png) · [배송 준비 중](05-admin/admin-shipments-ready-desktop.png) · [출고](05-admin/admin-shipments-ship-desktop.png) · [배송 중](05-admin/admin-shipments-shipped-desktop.png) · [배송 완료 확인](05-admin/admin-shipments-deliver-confirm-desktop.png) · [배송 전체](05-admin/admin-shipments-desktop.png) · [구매자의 배송 중](05-admin/order-shipped-by-admin-desktop.png) · [구매자의 배송 완료](05-admin/order-delivered-by-admin-desktop.png) · [연락처 오류](05-admin/checkout-phone-error-desktop.png) · [모자란 상품](05-admin/order-rejected-shortages-desktop.png) · [늦은 승인](05-admin/order-late-approval-desktop.png)
  - 화면 (390px): [분류](05-admin/admin-categories-mobile.png) · [상품](05-admin/admin-products-mobile.png) · [재고](05-admin/admin-inventory-mobile.png) · [배송](05-admin/admin-shipments-mobile.png) · [모자란 상품](05-admin/order-rejected-shortages-mobile.png) · [늦은 승인](05-admin/order-late-approval-mobile.png)
  - 화면 (dark): [상품](05-admin/admin-products-desktop-dark.png)
- **확인하지 못한 것**: 화면 낭독기(실제 읽기), Chrome 밖의 브라우저. 늦은 승인은 더미가 만들지 않는 상태라(§8.3의 경합) 취소한 주문의 저장본(`commerce-demo-state`)에 승인된 결제 한 줄을 넣고 다시 읽어 확인했다. 판정은 `OrderFlowTest`가 본다.
- **역할은 더미가 이메일로 정한다.** `admin@example.com`(`DemoAccounts.ADMIN_EMAIL`)으로 로그인하면 `ADMIN`, 그 밖은 `USER`다. 세션은 역할을 `commerce-demo-role`에 두고, 역할이 없는 옛 세션은 `USER`로 읽는다. 더미 백엔드는 관리자 호출을 `ADMIN`이 아니면 403으로 거절하고, 화면은 메뉴를 감추고 주소로 들어오면 안내를 보인다. 토큰의 `scope`로 바꾸는 것은 단계 06이다 (ADR-0004).
- **화면의 모양.** `/admin/{categories|products|inventory|shipments}` 네 주소가 탭 링크다(`/admin`은 분류). 왼쪽이 표(`<ds-grid>`), 오른쪽이 폼 패널이고 1024px 이하에서는 패널이 표 위로 온다. 표의 "할 일" 열에 버튼을 두어(`data-action` · `data-id`, 표에서 클릭을 한 번에 받는다) 마우스와 키보드가 같은 길로 간다. 상품 · 재고 · 배송 표는 이 열을 오른쪽에 붙여 두고, 버튼이 셋인 분류 표는 좁은 화면에서 이름을 가리지 않게 붙이지 않는다. 되돌릴 수 없는 일(비활성화 · 공개 · 배송 완료)은 확인 창을 거치고, 값을 받는 일(생성 · 이름 변경 · 등록 · 입고 · 출고)은 패널의 폼으로 한다.
- **쓰기 뒤의 표.** 분류는 나무 전체를 다시 읽고 상단 분류 메뉴도 새로 고친다. 상품 · 재고 · 배송은 응답으로 받은 행만 바꾼다. 필터에 맞지 않게 된 행은 목록에서 뺀다(공개한 상품은 "공개 전"에서, 출고한 배송은 "배송 준비 중"에서).
- **재고 화면은 공개한 상품의 목록에 상품마다 재고를 물어 붙인다.** F001 §6에 재고 목록 API가 없다(`GET /api/inventory/{productId}`뿐). 재고 행은 상품을 공개할 때 0으로 생기므로(§8.1) 공개 전 상품은 싣지 않는다. 입고의 `Idempotency-Key`는 상품 · 수량이 바뀌거나 입고가 끝나면 새로 만든다.
- **관리자 목록의 필터는 주소에 둔다** (`?status=`). 주문 내역과 같다. `cursor`는 주소에 두지 않고 "더 보기"로 잇는다.
- **`AddressRules.missing`을 `problems`로 바꿨다.** 빈 칸(`MISSING`)과 형식(`INVALID`)의 문구가 다르다. 칸마다 규칙을 도움말로 늘 보이고 `maxlength`를 건다.
- **페이지 크기 상수의 이름을 바꿨다.** `PRODUCT_PAGE_SIZE_*` → `PAGE_SIZE_*`. 상품 · 주문 · 관리자 목록 둘이 같은 규칙이다. 주문 목록의 한 페이지가 10건에서 20건이 됐다.
- **F001에 묻는 것** (PR 본문에 같은 목록):
  - 관리자 목록 둘의 순서를 생성 내림차순으로 적었다. 배송 준비 중은 오래된 것부터가 일하기 좋을 수 있다.
  - 관리자의 배송 목록 행에 주문 줄이 없어 화면이 무엇을 보내는지 보여 주지 못한다 (`shipment`는 주문 줄을 갖지 않는다, §5.7).
  - 재고 목록 API가 없어 상품마다 한 번씩 묻는다 (20건에 21번).
  - 송장 번호의 형식 · 길이가 F001에 없다. 화면은 비어 있지 않은지만 본다.
  - 분류 이름 · 상품 이름의 길이 규칙이 F001에 없다. 화면은 비어 있지 않은지만 본다.
