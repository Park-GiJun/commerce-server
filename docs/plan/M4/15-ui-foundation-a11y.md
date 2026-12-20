# M4-15. 화면 다듬기 1: 공통 부품 · 라우터와 셸 · 반응형 · 오류 문구

> 근거: [M4 "완료 기준"](../M4-console.md)의 오류 문구 · 768px · 키보드 항목 · [F001 §6 "오류"](../../design/F001-core-commerce-loop.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [client/README.md](../../../client/README.md). 선행: M4-03 · 04 · 05 · 13 · 14.
> 끝나면: 화면이 같이 쓰는 부품이 요청 중 · 실패 뒤 다시 시도 · 제출 폼의 뼈대를 내주고, 뒤로 가면 보던 자리로 돌아오고, 768px 이하에서 붙는 머리말이 두 줄이고, 키보드로 머리말의 메뉴 · 분류 패널을 드나들고, F001 §6의 에러코드가 모두 문구로 읽힌다. 이 부품을 화면(`feature`)에 적용하는 일은 M4-16 · 17 · 18이다.

화면 다듬기는 넷으로 나눠 동시에 한다(15 공통 · 16 구매자 탐색 · 17 구매 흐름 · 18 관리자). 이 단계는 `web`의 `ui` · `shell` · `app` · `Main.kt`, `styles.css`의 셸 · 공통 부품 · 반응형 규칙, `core`의 `ErrorText`, `contract`의 `ApiErrorCode`만 고친다. `web/feature/**`는 고치지 않았다.

## 단계

- [x] 1. 공통 부품: `Button`의 `busy`와 초점을 잃지 않는 비활성, `LoadView` · `ListLoadView`의 `onRetry`와 `rememberRetry`, 제출 폼의 뼈대 `SubmitState` (Claude)
- [x] 2. 라우터 · 셸: 스크롤 복원(`ScrollRestore`), 로그인 뒤 돌아가기(`?next=` · `replace`), 쿼리만 바뀌면 초점을 옮기지 않기, 건너뛰기 링크, 접은 메뉴와 분류 패널의 키보드 · 닫힘, 분류 나무의 불러오기 상태, 다시 읽는 횟수 줄이기 (Claude)
- [x] 3. 반응형: 768px 이하의 붙는 머리말, 머리말 높이 변수, 터치 대상, 769~1024px의 배치, 옆으로 넘기는 줄의 초점 테두리 (Claude)
- [x] 4. 오류 문구: `LOGIN_FAILED` · `USER_NOT_FOUND` · `EMAIL_DUPLICATED`, 문구의 숫자를 `CommerceRules`에서, 404 · 409 · 503의 문구, `Main.kt`의 문구를 `core`로 (Claude)
- [x] 5. `client/README.md`, 이 계획의 단계 표, 확인 (Claude)

## 확인 기준

- `client/`에서 `./gradlew :contract:allTests :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과한다 (`ErrorTextTest` · `LoginReturnTest`).
- 산출물을 띄워 390px · 800px · 1280px에서 가로 넘침과 콘솔 오류가 없다.
- 키보드: 첫 Tab이 건너뛰기 링크이고 Enter로 본문에 간다. 접은 메뉴를 펴면 첫 항목에 초점이 가고 Esc로 버튼에 돌아온다. "전체 분류"에서 Tab이 패널로 들어간다. 정렬을 방향키로 바꿔도 초점이 select에 남는다.
- 상품 목록에서 내려가 상품을 열었다가 뒤로 가면 보던 자리다. 로그인이 필요한 화면에서 로그인하면 그 화면으로 돌아오고 뒤로 가기가 로그인 화면으로 가지 않는다.

## 기록

### 한 것

- **`Button`의 `busy`**: 켜지면 `aria-busy` · `aria-disabled`를 달고 아이콘 자리에 스피너를 놓고 누름을 무시한다. 디자인 시스템이 `aria-disabled` 버튼의 포인터를 막고, Enter · Space와 `submit`은 `preventDefault`로 막는다. native `disabled`를 쓰지 않아 초점이 남는다.
- **`enabled = false`와 초점**: 초점이 있는 버튼이 native `disabled`가 되면 초점을 잃는다(지금의 폼이 `enabled = !busy`로 이렇게 쓴다). 꺼지는 순간 초점이 그 버튼에 있으면 `aria-disabled`로 막고, 초점이 없을 때만 `disabled`를 단다. 호출부를 고치지 않아도 지금의 폼에 바로 듣는다. Enter를 입력 칸에서 누른 제출(초점이 버튼에 없다)은 전과 같이 `disabled`다.
- **`LoadView` · `ListLoadView`의 `onRetry`**: 실패 상자의 action 자리에 "다시 시도" 버튼. 다시 부르는 손잡이는 `rememberRetry()`이고 그 `turn`을 `rememberLoad`의 키에 넣는다. "불러오지 못했습니다" · "다시 시도"는 `ErrorText`로 옮겼다.
- **`SubmitState`(`rememberSubmitState()`)**: 관리자 폼 여덟 벌과 구매자 폼이 손으로 쓰는 `submitted` · `busy` · `failure` · 첫 오류 초점을 한 곳에 모았다. `submit(firstInvalidId) { 요청 }` 하나로 쓴다. 호출부는 옮기지 않았다.
- **스크롤 복원 `ScrollRestore`**: `history.scrollRestoration`을 `manual`로 두고 `history.state`의 `scrollY`에 떠날 때의 자리를 남긴다(스크롤이 멈춘 뒤 150ms, `pushState` 직전, `pagehide`). `popstate`와 처음 열 때(새로 고침) 그 값을 읽어, 문서가 그 높이에 닿을 때까지 3초 동안 프레임마다 맞추고, 20프레임 동안 그 자리에 있으면 끝낸다. 사용자가 움직이면(휠 · 터치 · 키 · 누르기) 그만둔다. 값이 없는 기록으로 돌아가면 맨 위다. 내용이 3초보다 늦게 그려지는 화면을 위한 훅은 `ScrollRestore.settle()` · `ScrollRestore.pending`이다. "더 보기"로 이은 목록의 내용을 되살리는 일은 M4-16이다.
- **로그인 뒤 돌아가기**: 돌아갈 곳을 `Router`의 변수 대신 주소(`/login?next=<보던 주소>`)에 둔다. 새로 고쳐도 남는다. 돌아올 때 `replace`를 써 뒤로 가기가 로그인 화면으로 가지 않는다. 로그인이 필요한 화면의 안내에서 로그인으로 갈 때도 `replace`라 그 안내가 기록에 남지 않는다. `next`를 읽고 쓰는 규칙은 `core`의 `LoginReturn`이고 `/`로 시작하는 콘솔 안의 경로만 받는다(`//` · 역슬래시 · 공백 · 로그인 화면 자신은 버린다).
- **초점**: 경로가 바뀔 때만 본문으로 초점을 옮긴다. 쿼리만 바뀌면 그대로 둔다(정렬 select를 방향키로 바꿔도 초점이 남는다. `SortSelect`는 고치지 않았다).
- **건너뛰기 링크**: `Shell`의 첫 요소. 초점을 받을 때만 보이고 누르면 주소를 바꾸지 않고 본문에 초점을 준다. 문구는 새 `ShellText`에 뒀다.
- **접은 메뉴**: 버튼이 DOM에서 메뉴보다 뒤에 있어 펴도 Tab으로 가지 못했다. 펴면 첫 항목으로 초점을 옮긴다. Esc(있던 것) · 바깥 누르기 · 초점이 메뉴와 버튼 밖으로 나가기 · 항목 누르기로 닫힌다.
- **분류 패널**: 패널을 DOM에서 "전체 분류" 버튼 바로 다음으로 옮겨 Tab이 패널로 들어간다(전에는 대분류 링크와 순위 띠를 지나야 했다). 초점이 버튼과 패널 밖으로 나가면 닫힌다. 바깥 누르기의 범위도 분류 줄 전체에서 버튼 + 패널로 줄였다(순위 띠를 누르면 닫힌다).
- **분류 나무의 상태**: `CategoryMenu.load`(`Load`)를 더했다. `tree`는 그대로다. 한 번도 읽지 못한 채 실패하면 분류 줄에 "분류를 불러오지 못했습니다 · 다시 시도"가, 패널에 불러오는 중 · 실패 · 다시 시도가 나온다. 한 번 읽은 뒤의 실패는 앞의 나무를 둔다.
- **다시 읽는 횟수**: 분류 나무는 화면을 옮길 때마다가 아니라 처음과 로그인이 바뀔 때만 읽는다(관리자의 분류 화면은 고친 뒤 스스로 `refresh()`를 부른다). 순위 띠는 `Main.kt`가 넘기는 키를 `route`에서 "메인 화면인가"로 바꿔 처음과 메인을 드나들 때만 읽는다. 장바구니 수(`CartBadge`)는 전과 같이 이동마다 읽는다.
- **768px 이하의 머리말**: 붙는 높이가 상단 바 + 검색 줄 + 분류 줄 + 순위 띠로 약 206px이었다(390×844에서 화면의 4분의 1). 검색창과 순위 띠를 머리말 아래의 붙지 않는 줄(`.shell-sub`)로 내려 붙는 높이가 102px이다. CSS의 `order`가 아니라 `Shell`이 `matchMedia`로 자리를 옮겨 DOM 순서와 보이는 순서가 같다.
- **머리말 높이 변수 `--cm-header-height`**: `scroll-padding-top`(초점이 간 요소가 머리말 밑에 숨지 않는다), `--cm-sticky-top`, 분류 패널 · 인기 패널의 `max-height`가 쓴다. 붙는 머리말이 768px 이하에서도 두 줄이 되어 값을 다시 정의할 필요가 없어졌다. 768px 이하의 인기 패널은 붙지 않는 줄에 있어 `max-height`를 풀었다.
- **터치 대상**: 768px 이하 또는 `pointer: coarse`에서 `:root`와 `[data-density="comfortable"]`의 `--ds-density-control-sm` · `-md`를 `--cm-touch-target`(= `-lg`)으로 가리킨다. 390px에서 잰 높이: 메뉴 · 장바구니 · 검색 버튼 44, 로그인 버튼 44, 검색창 44, 칩 44, 정렬 select 44, 꼬리말 링크 44, 분류 패널의 링크 44. 빵부스러기 · 분류 패널의 링크 · 옆 메뉴 · 돌아가기 링크에는 `min-height`를 줬다.
- **769~1024px**: 메뉴 접기 · 이메일 숨김을 1024px로 앞당겼다(800px에서 상단 바가 넘쳤다). 상품 상세는 2단(그림 | 이름 · 구매 상자, 안내는 아래 한 줄), 장바구니 · 주문서 · 주문 상세는 1단, 메인의 기획전 줄은 1단이다. 기존 블록을 고치지 않고 파일 끝의 반응형 구역에 모았다. 옮긴 것은 셸 규칙뿐이다(768 블록의 메뉴 접기 → 1024 블록).
- **초점 테두리**: 옆으로 넘기는 줄 안의 `.shortcut` · `.shelf .product-card`도 테두리를 안쪽으로 그린다.
- **오류 문구**: `ApiErrorCode`에 `LOGIN_FAILED` · `USER_NOT_FOUND` · `EMAIL_DUPLICATED`를 더했다(F001 §6, 서버의 `UserErrorCode`와 같은 철자). `ErrorTextTest`가 프레임워크의 셋(`BAD_REQUEST` · `METHOD_NOT_ALLOWED` · `INTERNAL_ERROR`)을 뺀 모든 에러코드에 제 문구가 있는지 본다. "20가지" · "2MiB"는 `CommerceRules`에서 만든다(전에는 "2MB"였다. F001은 2MiB). 에러코드 없이 status만 온 404 · 409 · 503에 문구를 두고, 에러코드 `NOT_FOUND`도 404의 문구로 읽는다. `Main.kt`의 로그인 필요 · 없는 화면 문구는 `ShellText`로 옮겼다.
- **M4-11과의 관계**: [M4-11](11-shared-api-contract.md)의 1-5가 `ApiErrorCode`를 지우고 `libs/api`의 에러코드 enum으로 바꾼다. 지금 더한 셋은 서버 `UserErrorCode`에 이미 있는 이름이라 옮길 때 그대로 따라가고, `ErrorText`의 줄과 `ErrorTextTest`는 새 enum을 받도록 함께 옮기면 된다. 이름 · 값을 바꾸지 않았으므로 M4-11의 "옮기면서 이름 · 값 · 모양을 바꾸지 않는다"와 어긋나지 않는다.

### 감사의 지적 가운데 다르게 한 것

- **건너뛰기 링크의 문구 자리**: `ShopText`가 아니라 새 파일 `core/text/ShellText.kt`에 뒀다. 네 세션이 같은 파일의 끝에 줄을 더하면 충돌하고, 셸의 문구(분류 불러오기 실패 · 로그인 필요 · 없는 화면)를 함께 둘 곳이 필요했다.
- **머리말 높이 변수를 768px 이하에서 다시 정의**: 하지 않았다. 검색 줄과 순위 띠를 붙는 머리말에서 빼서 높이가 데스크톱과 같아졌다.
- **`enabled = false`가 초점을 떨어뜨리는 문제**: `enabled`의 뜻을 `aria-disabled`로 바꾸지 않았다. 늘 꺼져 있는 버튼(수량 1의 빼기 버튼)까지 Tab이 서게 되고, 입력 칸의 Enter 제출을 막던 native `disabled`가 사라진다. 초점이 그 버튼에 있을 때만 바꾼다.
- **터치 대상을 관리자 화면에도**: 하지 않았다. `compact`에서 `-sm`을 `-lg`(36px)로 올리면 표의 그림(`.grid-thumb`)이 행 높이를 꽉 채운다. 관리자 화면의 터치 크기는 표와 함께 봐야 해서 M4-18에 남긴다.

### 하지 않은 것

- `web/feature/**`의 호출부에 새 인자를 적용하는 일: 폼의 `enabled = !busy` → `busy`, 손으로 쓴 제출 뼈대 → `SubmitState`, `LoadView`의 `onRetry`, 목록 화면의 `ScrollRestore.settle()`. M4-16 · 17 · 18이 머지된 뒤에 한다.
- 버튼 · 제목 라벨 전체를 `core`의 `text`로 옮기는 일. README의 "화면 문구(에러 · 라벨)는 `core`의 `text`에 둔다"가 어디까지인지(오류 · 안내 문장만인가, "로그아웃" · "전체 분류" 같은 한 낱말 라벨과 `aria-label`까지인가) 정해야 한다. 셸에는 아직 `"주 메뉴"` · `"메뉴 열기"` · `"전체 분류"` · `"로그아웃"` · `"가지 담김"` 같은 문자열이 남아 있다. 새로 쓴 문구만 `ShellText` · `ErrorText`에 뒀다.
- `AdminText.IMAGE_FILE_HINT`의 "2MB". `ErrorText`의 "2MiB"와 어긋난다. `AdminText`는 M4-18의 파일이라 고치지 않았다.
- F001 · F002에 없는 새 기능.

### 검증

- (2026-12-20) `client/`에서 `./gradlew :contract:allTests :core:allTests :demo:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과했다(JDK 25). 새 테스트는 `ErrorTextTest` 4건 · `LoginReturnTest` 5건이고 jvm · js 둘 다로 돈다. `ContractTest`의 에러코드 읽기에 새 셋을 더했다. 돌리지 않은 것: 루트 빌드와 서버 테스트(서버 코드를 바꾸지 않았다), 개발 서버(`jsBrowserDevelopmentRun`. 네 세션이 같은 포트를 쓴다).
- (2026-12-20) 산출물을 정적 서버로 띄워 헤드리스 Chrome(Playwright)으로 봤다. `demo` 모드, light 테마.
  - 390×844(터치): 붙는 머리말 102px, 그 아래 줄 105px. 메인 · 상품 목록 · 인기 패널 · 관리자 상품에서 가로 넘침 0. 콘솔 오류 · 예외 0.
  - 키보드: 첫 Tab이 건너뛰기 링크, Enter 뒤 초점이 `<main>`. 메뉴를 펴면 초점이 첫 항목, Esc 뒤 메뉴 버튼, Tab으로 나가면 닫힌다, 바깥을 누르면 닫힌다. "전체 분류" 뒤 Tab이 패널의 첫 링크, Shift+Tab이 버튼, Esc로 닫히고 초점이 버튼, 검색창으로 초점을 옮기면 닫힌다. 1280px에서 정렬 select에 초점을 두고 ↓를 누르면 주소가 `?sort=PRICE_ASC`가 되고 초점이 select에 남는다.
  - 스크롤: 상품 목록에서 1,042px 내려가 상품을 열면 0, 뒤로 가면 1,042, 앞으로 가면 0. 700px에서 새로 고치면 700.
  - 로그인: `/cart`의 안내에서 로그인을 누르면 `/login?next=%2Fcart`, 새로 고친 뒤 로그인하면 `/cart`, 뒤로 가면 그 앞의 화면(로그인 화면이 아니다). 상품 상세의 "장바구니 담기"에서는 `/login?next=%2Fproducts%2FP0001`로 갔다가 상세로 돌아온다. `next` 없이 로그인하면 `/`.
  - 800×900: 메인 · 상품 상세 · 장바구니 · 관리자 상품에서 가로 넘침이 없다.
  - `busy` · 초점을 잃지 않는 비활성 · "다시 시도"는 쓰는 화면이 아직 없어, 확인용 화면을 임시로 넣어 보고 지웠다: `busy` 버튼은 `aria-disabled` · `aria-busy`가 붙고 스피너가 나오고 초점이 남으며 Enter · Space를 더 눌러도 동작하지 않는다. 초점이 있는 채 `enabled = false`가 되면 `disabled` 없이 `aria-disabled`이고, 초점이 없을 때 꺼지면 `disabled`다. 실패 상자의 "다시 시도"를 누르면 다시 불러 내용이 나온다.
  - 보지 못한 것: dark 테마, 실제 터치 기기와 화면 읽기 프로그램, `gateway` · `mixed` 모드(분류를 읽지 못했을 때의 "다시 시도"는 코드로만 확인했다), 주문 한 바퀴 전체를 키보드로 도는 것(M4-17의 화면이 바뀌는 중이다), 느린 응답에서의 스크롤 복원, 관리자 화면의 중간 너비.
- **완료 기준의 체크**: [M4](../M4-console.md)의 "오류 문구" · "768px · 키보드" 항목은 체크하지 않았다. 앞의 것은 화면 코드에 경로 · 에러코드 · enum 이름이 문자열로 남았는지 훑지 않았고, 뒤의 것은 모든 화면과 주문 한 바퀴를 보지 않았다. M4-16~18이 끝난 뒤 함께 본다.
- **화면**: [메인 390px](15-ui-foundation-a11y/main-390.png) · [내려간 상품 목록 390px](15-ui-foundation-a11y/products-scrolled-390.png) · [분류 패널 390px](15-ui-foundation-a11y/categories-390.png) · [메뉴 390px](15-ui-foundation-a11y/menu-390.png) · [상품 상세 800px](15-ui-foundation-a11y/product-800.png) · [장바구니 800px](15-ui-foundation-a11y/cart-800.png) · [건너뛰기 링크 1280px](15-ui-foundation-a11y/skip-link-1280.png).
