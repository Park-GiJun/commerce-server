# M4-19. 공통 부품 연결과 화면 문구 옮기기 1: 구매자 탐색 · 셸 · 공통 ui

> 근거: [M4-15](15-ui-foundation-a11y.md) "하지 않은 것" · [M4-16](16-buyer-browse-polish.md) "공통 묶음이 머지된 뒤 이을 자리" · [client/README.md](../../../client/README.md) "공통 부품 쓰는 법" · "규칙". 선행: M4-15 · 16 · 17.
> 끝나면: 탐색 화면이 M4-15의 공통 부품(다시 시도 · `busy` · 스크롤 복원 · 분류 나무의 불러오기 상태)을 쓰고, 탐색 화면 · 셸 · `ui`의 Kotlin 소스에 한글 문구가 남지 않는다. 새 기능은 없다.

후속은 셋으로 나눠 동시에 한다(19 탐색 · 셸 · 공통 `ui`, 20 구매 흐름, 21 관리자). 이 단계가 고친 곳은 `web`의 `feature/display` · `feature/catalog` · `feature/support`, `feature/common`의 `Breadcrumb` · `Price`, `shell`, `ui`의 `DsElements` · `MoreButton` · `AmountRow`, `core`의 `ShopText` · `ShellText` · `DisplayText` · 새 `UiText`, `styles.css`의 옆 메뉴 · 바로가기 규칙 두 줄이다.

## 단계

- [x] 1. 연결: 다시 시도, `busy`, 무효 수량, 스크롤 복원, 분류 나무의 불러오기 상태, 토스트의 동작 (Claude)
- [x] 2. 문구: 탐색 화면 · 셸 · `ui`의 한글 리터럴을 `core`의 `text`로 (Claude)
- [x] 3. `client/README.md`, M4 계획의 단계 표, 확인 (Claude)

## 확인 기준

- `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과한다.
- 이 단계의 범위에서 `[가-힣]`을 찾으면 Kotlin 소스에 남은 것이 없다.
- "더 보기"로 늘린 목록에서 상세에 갔다가 뒤로 오면 보던 자리다.
- 수량 칸에 0을 넣고 "장바구니 담기"를 누르면 담기지 않고 범위 안내가 나온다.

## 기록

### 연결

- **다시 시도**: 상품 상세 · 기획전 상세 · 고객센터 · 공지사항 · 공지 상세 · 자주 묻는 질문의 `LoadView`에 `onRetry`를 넘긴다(`rememberRetry`의 `turn`을 `rememberLoad`의 키에 넣었다). 메인의 네 영역은 손으로 센 `…Try` 대신 `rememberRetry`를 쓴다.
- **메인 영역의 실패 버튼**은 꼴이 공통 부품과 같았고(`Secondary` · `refresh-cw`) 글자만 "다시 불러오기"였다. `ErrorText.RETRY`("다시 시도")로 맞추고 `DisplayText.RETRY`를 지웠다. 작은 크기(`small`)는 한 줄짜리 상자라 그대로 뒀다.
- **`busy`**: 구매 상자의 "장바구니 담기", 상품 목록의 "더 보기", `ui/MoreButton`(시그니처는 그대로이고 안에서 `enabled = !loading`을 `busy = loading`으로 바꿨다. 관리자 표의 "더 보기"가 도는 동안 초점을 잃지 않는다).
- **무효 수량이면 담기를 막는다** (M4-16의 4 (a)). `QuantityStepper`의 `onInvalid`만으로는 마우스로 누를 때 막히지 않는다. 누르는 순간(mousedown) 칸이 초점을 잃어 직전 유효 수량으로 돌아가고, 손을 뗄 때(click)에는 이미 유효하기 때문이다. 그래서 구매 상자가 mousedown 때의 무효 여부를 쥐었다가 click에서 함께 본다(키를 누르거나 click이 끝나면 지운다). 막으면 버튼 아래 `role="status"` 문단에 `SalesText.quantityRange`를 보이고, 수량이 다시 정해지면 지운다. 키보드로는 칸을 떠날 때 칸이 유효 수량으로 돌아간 뒤에 버튼에 닿으므로 보이는 수량대로 담긴다.
- **스크롤 복원**: 상품 목록이 그려지면(남긴 목록은 첫 그리기, 아니면 첫 쪽이 온 뒤) 한 프레임 뒤 `ScrollRestore.settle()`을 부른다.
- **분류 나무의 불러오기 상태**: 분류 화면(`/categories/{id}`)은 나무를 읽기 전에 경로가 비어 제목이 "전체 상품"이고 가게 소개 문구가 붙고 옆 메뉴의 "전체 상품"이 지금 위치로 표시됐다. 이제 분류 이름을 모르는 동안(읽는 중 · 실패 · 없는 분류) 제목과 빵부스러기는 "분류의 상품"(새 문구 `ShopText.CATEGORY_PRODUCTS`)이고 소개 문구는 전체 상품에만 붙는다. 옆 메뉴는 나무가 비었을 때 "분류를 불러오는 중" 또는 "분류를 불러오지 못했습니다 · 다시 시도"를 놓는다. 메인의 분류 바로가기는 읽는 동안 `aria-busy`와 스피너를 둔다(실패의 "다시 시도"는 바로 위 분류 줄에 있어 되풀이하지 않았다).
- **토스트의 동작**: `toast(message, tone, action = ToastAction(label, onClick))`. 디자인 시스템의 `options.action`으로 넘긴다. 쓰는 화면은 아직 없다.
- **769~1024px의 상세 2단**: `.product-head` 안의 `.product-summary`(가격 · 배송비)는 한 줄로 맞게 놓인다. CSS를 고치지 않았다.

### 문구

- 옮긴 자리. 글자는 바꾸지 않았다.
  - `ShopText`: `CATEGORY_NAV`("분류") · `NARROW_CATEGORY` · `BREADCRUMB`("지금 위치") · `SORT` · `WON` · `BUY` · `PRICE` · `QUANTITY` · `ADD_TO_CART` · `VIEW_CART` · `GUIDE`
  - `ShellText`: `LOGOUT` · `MAIN_MENU` · `MENU_OPEN` · `MENU_CLOSE` · `THEME_TO_LIGHT` · `THEME_TO_DARK` · `CART_COUNT_SUFFIX` · `SEARCH` · `ALL_CATEGORIES` · `LARGE_CATEGORIES`
  - `UiText`(새 파일, `ui`가 쓰는 낱말): `MORE`("더 보기") · `ITEMS_AMOUNT`("상품 금액") · `SHIPPING_FEE`("배송비") · `TOTAL_AMOUNT`("결제 금액")
  - 이미 있던 상수를 쓴 것: 기획전 상세의 "첫 화면" → `ShellText.GO_MAIN`, 맞춤상품 안내의 "로그인" → `ShellText.LOGIN`
- **`가지 담김`은 꼬리 상수로 뒀다**(`CART_COUNT_SUFFIX`). 숫자는 배지의 보이는 글자이고 꼬리만 낭독기용 `sr-only`라, 함수로 합치면 마크업이 바뀐다.
- **남긴 것**: 이 단계의 범위에서 Kotlin 소스의 한글 리터럴은 없다. `core`의 `nav/Route`(화면 제목) · `MenuItem`(메뉴 이름) · `format/Format` · `rule/CartRules` · `store/SessionStore` · `gateway/JsonReader` · `model/ExactMath`에는 한글 문자열이 있다. 화면 코드(`web`)가 아니고 이번에 받은 파일이 아니라 두었다. `index.html`의 `<meta name="description">`도 그대로다.
- **세 세션에 걸친 같은 낱말**(합치는 것은 뒤에 한다)
  - "더 보기": `UiText.MORE`. 주문 내역 · 관리자 표가 저마다 문구를 넘긴다
  - "상품 금액" · "배송비" · "결제 금액": `UiText`. 장바구니 · 주문서 · 주문 상세의 금액 줄과 `SalesText.shippingFee`의 "배송비 …"
  - "수량": `ShopText.QUANTITY`. 장바구니 줄의 수량 칸 이름, `QuantityStepper`의 "수량 줄이기" · "수량 늘리기"(M4-20의 파일)
  - "로그인": `ShellText.LOGIN`. 로그인 화면(`AuthText`)
  - "다시 시도": `ErrorText.RETRY`. 관리자의 `PanelLoad`
  - "첫 화면" · "상품 목록" · "전체 상품": `ShellText.GO_MAIN` · `GO_PRODUCTS` · `ShopText.ALL_PRODUCTS`. 빈 장바구니 · 빈 주문 내역의 버튼
  - "장바구니 보기" · "장바구니 담기": `ShopText`. 장바구니 쪽에 같은 말이 있으면 겹친다
  - "원": `ShopText.WON`. `Format.won`이 같은 글자를 붙인다

### 하지 않은 것

- 실패한 화면에서 "다시 시도"가 실제로 다시 불러 내용을 그리는 것까지는 상품 상세만 봤다(아래). 고객 지원은 더미가 실패하지 않아 코드로만 확인했다.
- `ToastAction`을 쓰는 화면. 디자인 시스템의 토스트가 동작 버튼을 받아 부르는 것만 봤다.
- `core`의 `text` 밖에 있는 한글 문자열(위 "남긴 것")과 중복 낱말 합치기.
- `SubmitState`로 옮길 폼. 이 범위에는 제출 폼이 없다(자주 묻는 질문의 찾기는 주소만 바꾼다).

### 검증

- (2026-12-20) `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과했다(JDK 25). 돌리지 않은 것: `:contract` · `:demo`의 테스트(바꾸지 않았다), 루트 빌드와 서버 테스트, 개발 서버.
- (2026-12-20) 산출물을 임의 포트의 정적 서버로 띄워 헤드리스 Chrome(CDP)으로 봤다. `demo` 모드, 1280×900. 콘솔 예외 0.
  - 전체 상품에서 "더 보기" 두 번(60개) → 2,600px로 내려가 46번째 상품 → 뒤로: 120ms 뒤에 60개 · 2,600px, 1.3초 뒤에도 그대로. 앞으로 가면 0. 그 자리에서 새로 고치면 첫 쪽 20개와 문서의 끝(1,563px)이다(남긴 목록은 메모리에만 있다).
  - 상품 상세의 수량 칸에 0을 넣고 마우스로 "장바구니 담기"(누르고 120ms 뒤 뗌): 주소가 그대로이고 문단에 "수량은 1~99 사이로 입력해 주세요", 칸은 1로 돌아온다. +를 누르면 안내가 지워지고, 다시 누르면 로그인 화면으로 간다.
  - 800px · 1024px의 상세: 그림(320) | 이름 카드 · 그 아래 구매 상자, 안내는 아래 한 줄. 가격 · 배송비 줄은 이름 카드 안에 한 줄이고 가로 넘침이 없다.
  - 분류 나무의 상태는 `?backend=gateway`에서 `/api`가 1.5초 뒤 502를 주는 서버로 봤다. `/categories/C0001`: 읽는 동안 제목 · 빵부스러기 "분류의 상품", 부제 없음, 옆 메뉴 "분류를 불러오는 중" → 실패 뒤 "분류를 불러오지 못했습니다"와 "다시 시도". 메인의 바로가기는 읽는 동안 `aria-busy`. 상품 상세는 실패 상자에 "다시 시도"가 있고 누르면 다시 불러온다.
  - 디자인 시스템의 토스트에 동작을 넘기면 버튼이 나오고 누르면 `onClick`이 한 번 불린다.
  - 문구를 옮긴 뒤 같은 확인을 다시 돌려 글자가 같은지 봤다.
  - 보지 못한 것: dark 테마, 화면 읽기 프로그램, 실제 터치 기기에서의 무효 수량, 실제 gateway, 느린 응답에서 `busy`의 스피너(더미는 바로 답한다).
- (2026-12-22) 문구를 옮긴 작업 트리로 다시 봤다. `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution` 통과(JDK 25). `web`의 `feature/display` · `catalog` · `support`, `feature/common`의 여섯 파일, `shell` · `app` · `ui` · `Main.kt`에서 `[가-힣]`은 0건이다. 산출물을 임의 포트의 정적 서버와 헤드리스 Chrome(CDP)으로 띄워 `demo` 모드 1280×900에서 본 것: 메인 · 전체 상품 · 고객센터 · 공지사항 · 자주 묻는 질문 · 상품 상세의 제목 · 버튼 · `aria-label`이 옮기기 전과 같은 글자다. "더 보기" 두 번(60개) → 2,600px → 상세 → 뒤로: 150ms 뒤와 1.4초 뒤 모두 60개 · 2,600px. 수량 칸에 0을 넣고 마우스로 "장바구니 담기"(누르고 120ms 뒤 뗌): 주소 그대로, 안내 "수량은 1~99 사이로 입력해 주세요", 칸은 1. 다시 누르면 로그인 화면. 800px · 1024px의 상세에서 가격 · 배송비 줄은 이름 카드 안에 있고 가로 넘침이 없다. 콘솔 예외 0. 이번에 다시 보지 않은 것: 분류 나무의 읽는 중 · 실패(느린 502 서버), 실패 상자의 "다시 시도", 토스트의 동작 버튼(코드로만 대조했다).
