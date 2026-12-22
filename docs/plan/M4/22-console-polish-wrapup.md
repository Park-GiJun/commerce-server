# M4-22. 화면 다듬기의 마무리: 남은 정리와 완료 기준 확인

> 근거: [M4-19](19-wiring-and-text.md) · [M4-20](20-purchase-wiring-and-text.md) · [M4-21](21-admin-wiring-and-text.md)의 "하지 않은 것" · "겹치는 낱말", [M4 계획](../M4-console.md)의 완료 기준, [client/README.md](../../../client/README.md) "규칙". 선행: M4-19 · 20 · 21.
> 끝나면: 같은 뜻의 낱말이 `text` 한 곳에만 있고, `core`의 `text` 밖에 화면 문구가 없고, 주문 버튼이 `Button`이고, 장바구니에서 뺀 줄을 되돌릴 수 있고, M4 완료 기준 가운데 더미로 볼 수 있는 것을 직접 확인해 체크한다. 새 기능은 되돌리기 하나다.

## 단계

- [x] 1. 겹치는 낱말 합치기 (Claude)
- [x] 2. `core`의 `text` 밖 한글 옮기기 (Claude)
- [x] 3. 주문 버튼을 `Button(busy)`로, 표 안 버튼에 `aria-busy` (Claude)
- [x] 4. 장바구니 빼기의 「되돌리기」 (Claude)
- [x] 5. 완료 기준 확인과 거기서 찾은 수정 (Claude)

## 한 것

### 1. 겹치는 낱말

화면에 보이는 글자는 바꾸지 않았다. 규칙은 `client/README.md`의 "규칙 · 공통"에 적었다: 뜻이 같은 낱말은 한 곳, 영역을 가리지 않는 낱말은 `UiText`, 도메인의 낱말은 그 도메인의 파일.

| 낱말 | 남긴 곳 | 지운 곳 |
|---|---|---|
| 더 보기 | `UiText.MORE` | `OrderText.MORE` · `AdminText.MORE` |
| 전체 (필터의 "모두") | `UiText.ALL` | `OrderText.ALL` · `AdminText.ALL` · `SupportText.FAQ_ALL` |
| 돌아가기 (확인 창을 닫는 버튼) | `UiText.BACK` | `AdminText.BACK` · `OrderText.CANCEL_BACK` |
| 로그인 | `AuthText.LOGIN` | `AuthText.TITLE` · `AuthText.SUBMIT` · `ShellText.LOGIN` |
| 장바구니 보기 | `CartText.VIEW` | `ShopText.VIEW_CART` |
| 상품 금액 · 배송비 · 결제 금액 | `SalesText.ITEMS_AMOUNT` · `SHIPPING_FEE` · `TOTAL_AMOUNT` | `UiText`의 셋. `SalesText.shippingFee`의 "배송비 …"도 상수를 쓴다 |
| 상품 | `ShopText.PRODUCT` | `AdminLabelText.PRODUCT`, 메뉴 · 섹션 · 화면 제목의 리터럴 |
| 분류 | `ShopText.CATEGORY`(전 이름 `CATEGORY_NAV`) | `AdminLabelText.COLUMN_CATEGORY`, 섹션 이름의 리터럴 |
| 받는 사람 · 연락처 · 주소 | `CheckoutText.label(AddressField)` | `AdminLabelText.RECIPIENT_NAME` · `RECIPIENT_PHONE` · `ADDRESS` |
| 송장 번호 · 주문 번호 | `ShipmentText.TRACKING_NO` · `OrderText.ORDER_ID` | `AdminLabelText.TRACKING_NO` · `ORDER_ID` |
| 분류를 불러오는 중 · 분류가 없습니다 | `ShellText.CATEGORIES_LOADING` · `CATEGORIES_EMPTY` | `AdminText.LOADING_CATEGORIES` · `CATEGORY_EMPTY_TITLE` |
| 상품을 불러오는 중 (목록) | `ShopText.LOADING_PRODUCTS` | `AdminText.LOADING_PRODUCTS` |
| "…을(를) 공개했습니다" | `AdminText.published` | `DisplayText.published` |
| 다시 시도 | `ErrorText.RETRY` | 이미 한 곳이었다 (`AdminText.RETRY`는 M4-21에서 없어졌다) |

글자가 같지만 그대로 둔 것과 이유:

- **이메일**: `AuthText.EMAIL`은 로그인 칸의 이름, `SupportText.CONTACT_EMAIL`은 문의 창구의 이름(운영 시간 · 이메일 · 전화 · 1:1 문의의 한 칸)이다.
- **상품 목록**: `ShellText.GO_PRODUCTS`는 가는 버튼, `AdminLabelText.PRODUCT_LIST`는 표의 이름(재고 목록 · 배송 목록과 한 묶음)이다.
- **상태와 동작**: "공개"(`AdminText.PUBLISH` 버튼 / 상품 · 전시의 상태), "종료"(전시의 상태 / `endAction`), "출고"(`AdminText.SHIP` 버튼 / 배송 단계), "배송 완료"(`AdminText.DELIVER` 버튼 / 주문 · 배송의 상태), "주문 취소"(확인 창의 제목 · 버튼 / 주문 상태).
- **enum마다의 이름**: "배송 중" · "배송 완료"(주문 상태 / 배송 상태), "배송" · "주문 · 결제"(공지 분류 / 질문 분류), "상품"(공지 분류).
- **목록과 한 건**: "상품을 불러오는 중"(`LOADING_PRODUCTS` / `LOADING_PRODUCT`), "기획전을 불러오는 중"(`LOADING_EXHIBITIONS` / `EXHIBITION_LOADING`), "기획전"(영역 제목 / 한 건).
- **오류 문구와 화면 문구**: "로그인이 필요합니다"(401의 문구 / 화면 제목), "장바구니가 비어 있습니다"(`CART_EMPTY`의 문구 / 빈 상태 제목), "주문을 취소했습니다"(토스트 / 안내 카드 제목).
- **"아직"**: 단계의 상태(낭독용)와 시각이 없는 자리.
- **"대분류"**: `ShellText.LARGE_CATEGORIES`(분류 줄의 이름)와 `AdminText.depth(1)`(깊이 이름을 만드는 함수의 한 갈래). 뜻은 같지만 상수가 함수를 부를 수 없어 두었다.
- **닫기 · 그만두기**: `AdminText`에만 있다. 겹치지 않는다.

### 2. `core`의 `text` 밖 한글

- 새 파일 `text/NavText`: `title(route)`(화면 제목), `adminTitle(section)`("관리자 · …"), `label(MenuItem)`, `label(AdminSection)`. 낱말은 이미 있는 상수를 쓰고(`CartText.TITLE` · `OrderText.LIST_TITLE` · `SupportText.NOTICES` …) 없는 셋만 새로 뒀다(`ADMIN` · `INVENTORY` · `SHIPMENTS`).
- `nav/Route`의 `title`, `MenuItem.label`, `AdminSection.label`을 지웠다. `AdminLabelText.pageTitle`도 지워 "관리자 · "는 `NavText.adminTitle` 한 곳이다.
- `format/Format.won`의 "원"은 `ShopText.WON`을 쓴다.
- 화면에 나가지 않아 그대로 둔 것: `gateway/JsonReader`의 `JsonFormatException` 메시지(화면에는 `GatewayText.BROKEN_REPLY`가 나온다), `model/ExactMath`의 `ArithmeticException` 메시지, `rule/CartRules` · `store/SessionStore`의 `require` 문구.
- **범위 밖이라 두고 보고만 하는 것**: `demo`의 `Carts.kt`("공개된 상품만 장바구니에 담을 수 있습니다")와 `Orders.kt`의 `ORDER_AMOUNT_REFUSED`. `ApiException`의 메시지라 `ErrorText.of`가 그대로 화면에 낸다(서버가 주는 `message`를 흉내 낸 것이다). `demo/Inventory.kt`의 `check` 문구는 화면에 나가지 않는다. `index.html`의 `<meta name="description">`도 그대로다.

### 3. 버튼 · 표

- `ui/Button`에 `describedBy`(기본 `null`)를 더했고 주문서의 주문 버튼이 `Button(busy, describedBy)`다. 제출 시점의 값으로 판정하는 것(`CheckoutForm`)과 실패 문구 상자(`checkout-submit-error`)의 연결은 그대로다.
- `ui/GridHtml.actionButtonHtml`의 인자 `disabled`를 `busy`로 바꿨다(쓰는 곳이 전부 "처리 중"이었다). 처리 중인 행의 버튼은 `aria-busy`다. native `disabled` 대신 `aria-disabled`를 쓰는 것은 5번에서 바꿨다.

### 4. 장바구니 빼기의 되돌리기

- 줄을 빼면 토스트 "장바구니에서 뺐습니다"에 「되돌리기」가 붙는다. 누르면 뺄 때 화면에 보이던 수량으로 `setCartLine`을 다시 보내고, "장바구니에 다시 담았습니다" 토스트와 함께 초점이 「담은 상품」 제목으로 간다. 빈 장바구니가 된 뒤에도 같다(목록이 다시 그려진다).
- 다시 담기가 거절되면(20줄 한도, 공개가 끝난 상품, 서버 오류) `ErrorText`의 문구를 토스트로 낸다. 그 사이 같은 상품이 다시 담겨 있으면 아무것도 하지 않는다(수량을 덮지 않는다).
- 동작이 있는 토스트는 10초 떠 있다(`ui/DsElements`, 디자인 시스템의 info 기본은 3초다). 초점이나 마우스가 올라가 있으면 멈춘다. 장바구니 화면을 떠나면 되돌리기 토스트를 닫는다(`toast`가 닫는 함수를 돌려준다).
- 알고 둔 것: 다시 담은 줄은 원래 자리가 아니라 맨 뒤에 온다(장바구니는 담은 시각 순이고 F001에 자리를 되살리는 API가 없다). 키보드로는 「담은 상품」 제목에서 Tab으로 남은 줄 · 요약 · 꼬리말을 지나야 토스트에 닿는다(토스트 영역이 문서의 끝이다. 두 줄 남았을 때 16번). 닿으면 시간이 멈추고 Enter로 되돌린다. 빼는 순간 초점을 토스트로 옮기면 줄을 잇달아 빼는 흐름이 끊겨 옮기지 않았다.

### 5. 확인하다 찾아 고친 것

- **관리자 표의 초점.** 표 안 버튼을 눌러 확인 창을 거친 뒤(상품 공개 · 이벤트/기획전 공개 · 종료 · 배송 완료) 행이 처리 중으로 바뀌면 버튼이 `disabled`가 되고, 표가 행을 다시 그리면서 초점이 문서로 떨어졌다. 처리 중인 버튼은 `aria-disabled`로 막고(`DsGrid`가 그 누름을 버린다), `DsGrid`가 행을 바꿀 때 초점이 표 안 버튼에 있었으면 같은 행의 버튼(같은 동작, 없으면 그 행의 다른 동작)으로 되돌린다. 그 행에 버튼이 없어졌으면 표가 초점을 받는다.
- **출고 뒤의 초점.** 출고 폼이 닫히며 초점이 사라졌다. 그 행의 「배송 완료」 버튼으로 간다.
- **분류 이름 변경 뒤의 초점.** 이름을 바꾸거나 그만두면 폼이 닫히며 초점이 사라졌다. 그 분류의 이름 변경 버튼으로 돌아간다(`IconButton`에 `id` 인자를 더했다).
- **기획전 기간 글자의 대비.** light에서 `.exhibition-period`(`--ds-color-text-tertiary`)가 옅은 바탕 위에서 4.20~4.43:1이었다. `--ds-color-text-secondary`로 바꿨다.

## 하지 않은 것

- `demo`의 예외 메시지 둘을 `text`로 옮기기(위 2번). 더미가 서버의 `message`를 흉내 내는 자리라, 옮길지 지울지는 gateway에 붙일 때(M4-06) 응답의 `message`를 어떻게 쓸지와 함께 정한다.
- `PanelLoad`를 `LoadView`로 합치기(M4-21의 "하지 않은 것" 그대로다).
- 되돌린 줄을 원래 자리에 놓기, 빼는 순간 초점을 토스트로 옮기기(위 4번).
- gateway 모드의 한 바퀴(M4-06), 화면 읽기 프로그램으로 듣기, 실제 터치 기기.

## 확인 기록

2026-12-22. 산출물(`:web:jsBrowserDistribution`)을 임의 포트의 정적 서버로 띄우고 헤드리스 Chrome(CDP)으로 봤다. `demo` 모드. 콘솔 오류 · 예외는 모든 확인에서 0이다.

### 화면 코드의 리터럴 (완료 기준 "오류 문구")

- `web`의 Kotlin 소스에서 `[가-힣]` 0건, `"/api"` · `"/admin"` · `"/products"` 꼴의 경로 리터럴 0건, 대문자 스네이크 꼴(`"PENDING"` · `"CART_EMPTY"`) 리터럴은 `platform/FetchTransport`의 HTTP 메서드 `"GET"` 하나다(서버 계약 값이 아니다).
- `ErrorTextTest` "서비스가 내는 에러코드는 모두 제 문구가 있다"가 `ApiErrorCode` 전부를 돈다(프레임워크 코드 셋 `BAD_REQUEST` · `METHOD_NOT_ALLOWED` · `INTERNAL_ERROR`만 공통 문구다). 이미 있던 테스트라 새로 쓰지 않았다.

### 폭 (완료 기준 "768px 이하")

라우트 24개를 360 · 390 · 768px에서 열어, 문서의 가로 넘침, 화면 밖으로 나간 요소(가로 스크롤 상자 안은 뺀다), 조작부(링크 · 버튼 · 입력 칸)가 다른 요소에 가려지는지(가운데 점의 맨 위 요소)를 봤다.

- 비로그인: `/login`, `/cart`(로그인 안내)
- 회원: `/`, `/products`, `/categories/C0001`, `/products?q=Kadenz`, `/products?q=zzzz`(빈 결과), `/products/P0144`, `/exhibitions/{id}`, `/cart`(한 줄), `/checkout`, `/orders`, `/orders/{id}`(결제 완료 · 배송 조회), `/support`, `/notices`, `/notices/N0003`, `/faq`, `/nowhere`
- 관리자: `/admin/categories` · `products` · `inventory` · `shipments` · `promotions` · `exhibitions`

결과: 세 폭 모두 문서의 가로 넘침 0, 화면 밖 요소 0. 구매자 화면은 가려진 조작부 0. 관리자의 표(배송 · 이벤트 · 기획전)는 가로로 넘기는 표라, 오른쪽에 붙는 「할 일」 열 아래로 머리줄의 정렬 버튼이 지나간다. 끝까지 넘기면 마지막 열이 「할 일」 열의 왼쪽에 다 보인다(390px에서 배송 표의 「송장 번호」 151~281px, 「할 일」 281~377px). 가로 스크롤은 "쓸 수 있다"로 봤다.

### 키보드 (완료 기준 "키보드만으로 주문 한 바퀴")

Tab · Shift+Tab · Enter · Space · ↓만 보냈다(마우스 이벤트 없음). 1280px과 390px에서 같은 길을 끝까지 갔다. 단계마다의 초점:

| 단계 | 누른 것 | 주소 | 초점 |
|---|---|---|---|
| 첫 Tab | Tab | `/` | 「본문으로 건너뛰기」 → Enter 뒤 `main` |
| 분류 | 「전체 분류」에서 Enter, Tab, Enter (390px은 Shift+Tab으로 「메뉴 열기」를 지나 「전체 분류」) | `/categories/C0001` | 버튼 → 패널의 첫 분류 「게이밍 기어」 → `main` |
| 검색 | 검색창에 "Kadenz", Enter | `/products?q=Kadenz` | 검색창 → `main` (결과 16개) |
| 정렬 | 정렬 칸에서 ↓ | `…&sort=PRICE_ASC` | 정렬 칸에 그대로 |
| 상세 | 첫 상품 카드에서 Enter | `/products/P0033` | 카드 링크 → `main` |
| 담기 | 「수량 늘리기」 Space, 「장바구니 담기」 Enter | `/login?next=…` | 이메일 칸 |
| 로그인 | 이메일, Enter | `/products/P0033` | `main`. 다시 수량 · 「장바구니 담기」 Enter → 버튼에 그대로 |
| 장바구니 | 「장바구니 보기」 Enter | `/cart` | `main` (한 줄, 수량 2) |
| 주문서 | 「주문하기」 Enter | `/checkout` | `main` → 첫 칸. 빈 채 Enter면 세 칸의 오류가 나오고 첫 칸에 그대로 |
| 주문 접수 | 세 칸을 채우고 주문 버튼에서 Enter | `/orders/{id}` | `main`. "재고 확인 중" → 3.5초 안에 "결제 대기" |
| 결제 거절 | 카드 칸에 `…0000`, Enter | 같은 주소 | 카드 칸. "결제가 거절됐습니다 (잔액 부족)…" |
| 결제 승인 | 다른 번호, Enter | 같은 주소 | 안내 카드의 제목 「결제가 끝났습니다」 |
| 주문 내역 | 메뉴의 「주문 내역」 Enter (390px은 「메뉴 열기」 Enter 뒤 첫 항목에서 Tab) | `/orders` | `main` → 주문 카드의 링크 |
| 배송 조회 | 주문 카드에서 Enter | `/orders/{id}` | `main`. 「배송 조회」 카드에 배송 준비 중 · 송장 번호 · 받는 사람 · 연락처 · 주소 |

주문 버튼은 `type=submit`, `aria-describedby="checkout-submit-error"`다.

### dark

- 같은 24개 라우트를 dark로 390 · 768px에서 열어, 글자색과 바탕색의 대비를 계산했다(4.5:1, 큰 글자 3:1. 그림 · 그라데이션 위의 글자는 계산에서 뺐다). 모자란 곳 0.
- 메인 · 주문 상세 · 관리자 배송의 화면을 그림으로 떠서 눈으로 봤다. 깨진 색이나 밝은 채로 남은 상자가 없다.
- light도 390px에서 같은 계산을 했고 위 5번의 기획전 기간 글자만 걸렸다(고쳤다).

### 느린 응답과 실패

더미는 바로 답하고 같은 프로세스 안에서 돌아 브라우저 쪽에서 늦출 수 없다. `CommerceApi`를 감싸 호출마다 지연 · 503을 넣는 확인용 래퍼를 `app/Backend.kt`에 잠깐 끼워 따로 빌드한 산출물로 봤다. 래퍼와 그 한 줄은 커밋하지 않았고, 다른 확인은 모두 래퍼가 없는 산출물로 했다.

- **busy 버튼** (1.5초 지연): 「장바구니 담기」 · 「더 보기」 · 주문 버튼 · 「결제하기」 · 「대분류 만들기」 · 출고 폼의 「출고」가 `aria-busy` · `aria-disabled`이고 스피너가 돌며 native `disabled`가 아니다. 누른 버튼에 초점이 남는다. 주문 버튼을 도는 동안 한 번 더 눌러도 주문은 한 건이다.
- **실패 상자와 「다시 시도」** (503): 장바구니 · 주문서 · 주문 상세 · 주문 내역 · 관리자의 분류 나무가 "불러오지 못했습니다"와 503의 문구, 「다시 시도」를 보이고, 누르면 불러오는 중을 거쳐 내용이 나온다.
- **분류 나무**: 읽는 동안 분류 화면의 제목 · 빵부스러기는 "분류의 상품", 옆 메뉴는 "분류를 불러오는 중". 실패하면 분류 줄과 옆 메뉴에 "분류를 불러오지 못했습니다"와 「다시 시도」. 누르면 분류 이름이 돌아온다. 관리자의 분류 나무도 읽는 중 · 실패 · 다시 시도를 봤다.
- **주문 실패**: 주문 버튼 위 상자에 문구가 나오고 초점은 버튼에 남는다.
- **장바구니**: 빼기가 실패하면 줄이 남고 오류 토스트, 되돌리기가 거절되면 오류 토스트가 나오고 장바구니는 그대로다.
- **표 안 버튼**: 배송 완료를 처리하는 동안 그 행의 버튼이 `aria-busy` · `aria-disabled`이고 초점이 남는다. 끝나면 초점은 표(「배송 목록」)에 있다. 출고 뒤에는 그 행의 「배송 완료」, 이름 변경 · 그만두기 뒤에는 그 분류의 이름 변경 버튼이다.

### 관리자 폼의 실제 제출

1280px, 관리자 계정. 빈 채로 내면 칸의 오류가 나오고 첫 틀린 칸에 초점이 간다(분류 · 상품 · 입고 · 이벤트 · 기획전).

- 분류 생성("확인용 대분류") → 이름 변경(라벨 "C0039 · 대분류의 새 이름", 버튼 「이름 바꾸기」 · 「그만두기」) → 「+ 중분류」(패널이 「중분류 만들기」로 바뀐다)
- 상품 등록(소분류 · 이름 · 설명 · 가격) → 표의 「공개」 → 확인 창 → "…공개했습니다"
- 입고: 행의 「입고」 → 라벨 「입고 수량」 → 5개 → "…5개를 입고했습니다. 가용 재고는 5개입니다"
- 출고: 행의 「출고」 → 라벨 「송장 번호」 → 확인 창 → "송장 번호 TRK-0001로 출고했습니다" → 「배송 완료」 → 확인 창 → "배송 완료로 바꿨습니다"
- 이벤트(알림 띠) · 기획전(상품 셋)을 초안으로 만들고 공개 → 메인의 띠가 "확인용 알림"이고 기획전 탭의 맨 앞이 "확인용 기획전"이다

### 되돌리기

세 줄을 담고: 키보드로 첫 줄을 뺀다(초점은 「담은 상품」) → Tab 16번에 토스트의 「되돌리기」 → 초점을 둔 채 11초가 지나도 토스트가 남는다 → Enter → 세 줄(되돌린 줄이 맨 뒤, 수량 3 그대로), 토스트 "장바구니에 다시 담았습니다", 초점 「담은 상품」. 세 줄을 모두 뺀 빈 장바구니에서 되돌리기를 눌러도 목록이 돌아오고 배지의 수가 맞는다. 뺀 뒤 다른 화면으로 가면 되돌리기 토스트가 닫히고, 두면 10초 뒤 닫힌다.

### 판매 규칙과 테스트의 짝 (완료 기준 "더미 백엔드")

| 규칙 | 테스트 |
|---|---|
| 장바구니 수량 1~99 · 20줄 | `core` "장바구니 수량은 1~99개이고 줄은 20개까지다" · "장바구니에 담으면 있던 수량에 더하고 99개에서 멈춘다", `demo` "수량은 1~99개다" · "스물한 번째 줄은 거절되지만 있던 줄은 바꿀 수 있다" |
| 배송비 | `core` "5만 원부터 배송비가 없다" |
| 줄 금액 · 결제 금액 | `core` "장바구니 금액은 단가 × 수량의 합이다" · "결제 금액은 상품 금액 + 배송비다", `demo` "금액은 단가 × 수량에 배송비를 더한 것이다" |
| 재고가 모자라면 전체 거절 | `demo` "한 줄이라도 모자라면 주문 전체가 거절된다" · "품절 상품은 담을 수 있지만 주문은 거절된다" |
| 결제 시한 30분 | `core` "결제 시한은 30분이고 5분 더 지나면 만료된다", `demo` "주문은 재고가 잡힐 때까지 PENDING 이고 그 뒤 30분 동안 결제를 기다린다" · "결제하지 않은 주문은 시한 5분 뒤 만료되고 재고가 돌아온다" |
| 모의 PG | `demo` "모의 PG 는 끝 네 자리로 거절을 정한다" · "거절은 오류가 아니고 회원은 다시 결제할 수 있다" |
| 결제 전 취소 | `core` "취소는 결제 전에만, 배송은 결제 뒤에만 있다", `demo` "회원은 결제 대기일 때만 취소하고 재고가 돌아온다" |

빠진 규칙은 없다.

### 빌드와 테스트

- `client/`에서 `./gradlew allTests :web:checkStructure :web:jsBrowserDistribution` 통과(JDK 25).
- 새 테스트: `RouteTest` "화면 제목과 메뉴 이름은 문구 파일에서 나온다". 고친 테스트: `AdminTest`의 섹션 이름 · 관리자 제목.
- 돌리지 않은 것: 루트 빌드와 서버 테스트(서버 코드를 바꾸지 않았다), 개발 서버, gateway · mixed 모드.

### 완료 기준

체크한 것: `allTests`와 배포 산출물, 더미 백엔드의 판매 규칙과 테스트, 오류 문구와 화면 코드의 리터럴, 768px 이하와 키보드 한 바퀴. 체크하지 않은 것: gateway 경유의 한 바퀴(M4-06).
