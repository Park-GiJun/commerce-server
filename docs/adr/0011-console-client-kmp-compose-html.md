# ADR-0011. 콘솔은 `client/`의 Kotlin Multiplatform JS + Compose HTML로 만들고, 계약 · 공통 · 더미 · 웹 계층으로 나눈다

- 상태: Accepted · 2026-12-07
- 관련: [F001 §6 · §10](../design/F001-core-commerce-loop.md), [ADR-0001](0001-inherit-trading-server-skeleton.md), [ADR-0006](0006-api-version-by-header.md), [ADR-0015](0015-shared-api-contract-source.md)(`contract` 모듈의 소스를 `libs/api`로 옮기고 "계약 값이 두 곳에 있다"는 결과를 바꾸는 결정), [M4](../plan/M4-console.md), `CLAUDE.md` "모노레포 구조", trading-server ADR-0008 · ADR-0009

## 맥락
- 콘솔(프런트엔드)은 F001 §10의 M4다. 백엔드의 핵심 루프(M1)는 만드는 중이라 붙일 API가 아직 없다. 화면은 백엔드를 기다리지 않고 만들되, 나중에 같은 화면이 gateway에 붙어야 한다.
- 화면과 화면 뒤의 로직(금액 계산, 장바구니 규칙, 주문 상태)을 백엔드와 같은 언어인 Kotlin으로 쓰려 한다.
- 개인 디자인 시스템 `@gijunpark/design-system`이 있다. 토큰(`--ds-*`)은 CSS 변수, 원시 컴포넌트는 CSS 클래스(`.ds-*`), 동작이 있는 컴포넌트(`<ds-grid>` · `<ds-select>` · 모달 · 토스트)는 Shadow DOM 없는 커스텀 요소다. 모두 DOM 위에서 동작한다.
- trading-server의 콘솔이 같은 스택 · 같은 계층으로 이미 돌고 있다 (trading ADR-0008 · ADR-0009). 이 저장소는 골격을 거기서 승계했다 (ADR-0001).
- 상품 목록 · 상세는 로그인 없이 보는 공개 화면이다 (F001 §6).

## 결정
- **스택은 Kotlin Multiplatform + Kotlin/JS + Compose HTML이다.** 화면은 Compose HTML이 DOM으로 그리고, 화면 뒤의 로직은 공통 Kotlin이다. JavaScript · TypeScript 소스를 두지 않는다.
- **위치는 `client/`이고 루트 Gradle 빌드에 넣지 않는 독립 빌드다.** 자기 `settings.gradle.kts` · wrapper · `gradle/libs.versions.toml`을 가진다. 백엔드의 `build-logic` · 버전 카탈로그 · JDK 툴체인과 엮이지 않는다.
- **모듈은 넷이고 의존은 아래로만 흐른다**: `web` → `demo` → `core` → `contract`. 패키지 루트는 `com.gijun.commerce.client.<module>`이다.

| 모듈 | 담는 것 | 의존 | 타깃 |
|---|---|---|---|
| `contract` | 서버와의 약속을 옮긴 상수: API 경로 · 쿼리 이름 · 헤더 · 에러코드(F001 §6), 와이어 enum(F001 §3 · §5 · §7), 판매 규칙 값과 ID 형식(F001 §2 · §3) | 없음 | js · jvm |
| `core` | 화면 모델, 포맷, 라우트, 화면 문구, `CommerceApi` 포트와 `ApiException`, 그 HTTP 구현 `GatewayCommerceApi`(`gateway`), 플랫폼 포트(`KeyValueStore` · `EpochClock` · `HttpTransport`), 공통 상태(`SessionStore` · `ThemeStore`), 불러오기 상태 `Load` | `contract`, coroutines | js · jvm |
| `demo` | `CommerceApi`의 더미 구현 `DemoCommerceApi`. F001의 규칙을 순수 로직으로 흉내 낸다 | `core` | js · jvm |
| `web` | 브라우저 앱: Compose HTML 화면, 디자인 시스템을 감싼 부품, 브라우저 어댑터(`localStorage` · `Date.now()` · history), 정적 자원 | `core`, `demo`, Compose | js |

- **`web` 안은 다섯 패키지로 나누고 의존은 한쪽으로만 흐른다.** 화면 하나가 불러오기 · 상태 · 폼 · 마크업을 한 파일에 다 갖지 않게 하려는 것이다. 파일을 나누는 기준과 이름 규칙은 `client/README.md`의 "구조" · "규칙"에 두고, 의존 방향은 `web`의 Gradle 태스크 `checkStructure`가 본다.

| 패키지 | 담는 것 | import해도 되는 `web` 패키지 |
|---|---|---|
| `platform` | 브라우저 어댑터 (`localStorage` · `Date.now()` · fetch · 파일 읽기) | 없음 |
| `app` | `core` · `demo`의 공통 상태를 Compose 상태로 옮기는 껍데기 (`Backend` · `Session` · `Theme` · `Router` · `CategoryMenu` · `CartBadge`) | `platform` |
| `ui` | 도메인을 모르는 부품. 디자인 시스템을 감싼 것이다. API를 부르지 않고 `core`의 화면 모델 · 규칙 · 라우트를 받지 않는다 (포맷한 글자와 원시 값만 받는다) | `platform`, `app`의 `Router`(앱 안 링크) |
| `shell` | 상단 바 · 검색창 · 분류 줄 | `platform`, `app`, `ui` |
| `feature/<영역>` | 화면. 영역마다 패키지 하나(`display` · `catalog` · `cart` · `checkout` · `order` · `auth` · `admin/<섹션>`)이고, 라우트의 진입점 `<Name>Page`와 그 영역만 쓰는 조각을 둔다 | `platform`, `app`, `ui`, `feature/common` |

  - 영역끼리는 서로 import하지 않는다. 두 영역 이상이 쓰는 도메인 부품(상품 그림 · 가격 · 수량 입력 · 빵부스러기 · 주문 줄 같은 것)은 `feature/common`에 둔다. 관리자 섹션끼리도 같고, 여러 섹션이 쓰는 것은 `feature/admin` 바로 아래와 `feature/admin/display`(이벤트 · 기획전 공통)에 둔다.
  - 라우트를 화면에 잇는 일은 패키지 루트의 `Main.kt`만 한다.
  - 순수 계산 · 판정 · 문구는 `web`에 두지 않고 `core`(`rule` · `text` · `format`)에 두어 jvm · js 테스트를 받게 한다.

- **`contract`의 값은 F001과 같은 이름 · 같은 철자다.** 문서에 없는 값은 넣지 않는다. F001이 status만 정한 오류는 코드 이름이 생길 때까지 비워 둔다. 계약이 바뀌면 F001을 먼저 고치고 이 모듈을 따라 바꾼다.
- **라벨 · 문구는 `contract`에 두지 않는다.** 와이어 enum은 이름만 갖고, 한국어 라벨과 에러 문구는 `core`의 `text`가 붙인다.
- **공통 모듈은 `jvm()` 타깃도 함께 빌드한다.** 브라우저 API(`kotlinx.browser` · `kotlin.js.*`)가 공통 코드에 들어오면 jvm 컴파일이 깨진다. 테스트는 `jvmTest`와 `jsNodeTest` 둘 다로 돈다.
- **플랫폼이 주는 것은 포트로 받는다.** 키-값 저장은 `KeyValueStore`, 현재 시각은 `EpochClock`이다. 웹은 `localStorage` · `Date.now()`로 구현한다. 저장 키는 `core`의 `StorageKeys` 한 곳에 둔다. 공통 상태는 `StateFlow`로 내고 웹이 Compose 상태로 옮겨 읽는다.
- **화면은 `CommerceApi`만 부른다.** 처음 구현은 `DemoCommerceApi` 하나다. gateway에 붙일 때 같은 포트의 HTTP 구현을 더하고 화면은 고치지 않는다. 실패는 `ApiException(code, message)`로 던지고 `code`는 서버의 에러코드 문자열이다.
- **금액 · 수량은 `Long`이다** (F001 §2). `<ds-grid>`에 넘길 때만 숫자로 바꾼다.
- **디자인 시스템은 패키지의 생성물을 복사해 커밋한다** (`client/web/src/jsMain/resources/ds/` · `fonts/`). 버전은 `ds/VERSION`에 적는다. 직접 고치지 않는다. 화면 CSS는 `--ds-*` 토큰과 `.ds-*` 클래스만 쓰고 숫자 색 · hex를 직접 쓰지 않는다. 앱 변수는 `--cm-*`이고 `styles.css` 한 곳에서 기존 토큰을 가리키기만 한다. 데이터 표는 `<ds-grid>`, 확인창 · 토스트는 `DsElements`를 쓴다.
- **구매자 화면의 구성은 지마켓을 참고하고, 스타일은 디자인 시스템으로 입힌다.**
  - 지마켓에서 참고하는 것은 화면 구성 · 정보 배치 · 흐름이다: 상단의 분류 메뉴로 좁혀 가는 상품 목록, 카드로 늘어놓은 상품, 상품 상세의 구매 상자(가격 · 배송비 · 수량 · 담기), 줄 목록과 금액 요약이 나란한 장바구니, 장바구니 → 주문서 → 결제 → 주문 내역으로 이어지는 순서.
  - 색 · 타이포 · 컴포넌트는 디자인 시스템 것만 쓴다. 지마켓의 로고 · 브랜드 색 · 이미지 · 문구는 가져오지 않는다.
  - 레퍼런스에 있어도 F001에 없는 기능은 만들지 않는다. 필요하면 F001을 먼저 고친다. 상품 이미지 · 검색 · 정렬은 F001 §2 · §5.2에 있다.
- **관리자 화면은 목록과 폼 패널이고 밀도는 `compact`다. 목록은 표, 위계가 있는 분류는 나무 목록이다.** 셸 · 토큰 · 테마는 구매자 화면과 같다.
  - 평평한 목록(상품 · 재고 · 배송 · 이벤트 · 기획전)은 `<ds-grid>`의 행으로 놓고 행에서 일을 한다.
  - 분류는 표에 펴지 않는다. 대분류마다 묶음(카드) 하나를 두고 그 안에 중분류와 소분류를 들여 놓는다. 위계는 묶음과 들여쓰기가 말하므로 "단계" · "상위 분류" 같은 칸을 두지 않는다. 디자인 시스템에 나무 목록 컴포넌트가 없어 `web`이 토큰으로 만든다.
  - 표는 옆의 카드와 같은 표면으로 보이게 한다: 카드와 같은 반경 · 테두리, 세로선 없음, 머리줄은 띠 대신 옅은 글자. `<ds-grid>`의 컴포넌트 토큰(`--ds-grid-*`)을 `styles.css`에서 다른 `--ds-*` 토큰으로 가리키게 하고, 토큰으로 안 되는 것만 `.ds-grid-*` 클래스를 덮어쓴다. 생성물(`ds/`)은 고치지 않는다.
  - 행의 동작은 조용한 버튼으로 둔다. 상태는 예외(비활성 같은 것)만 표시하고, 위험을 뜻하는 색은 확인 창에서만 쓴다.
- **셸은 사이드바 없이 상단 바와 그 아래의 분류 줄이다.** 상단 바에는 상표 · 메뉴(상품 · 장바구니 · 주문 내역 · 관리자) · 계정 · 테마 버튼이, 분류 줄에는 전체 분류를 펴는 버튼과 대분류가 놓인다. 디자인 시스템에 앱 셸 컴포넌트가 없으므로 `web`의 `shell/Shell`이 셸 토큰(`--ds-shell-header-height` · `--ds-nav-item-*`)으로 만든다. 768px 이하에서는 메뉴를 접고 분류 줄은 가로로 민다.
- **기본 테마는 light이다. 본문 밀도는 화면마다 건다**: 구매자 화면은 `comfortable`, 관리자 화면은 `compact` (`<main>`의 `data-density`). 테마는 시스템 설정을 따르지 않는다. 상단 바의 버튼으로 바꾸고 고른 값을 남긴다. 강조색은 디자인 시스템의 brand 토큰이다.
- **개발 서버 포트는 19630이다.** 백엔드 모듈의 196xx 표와 겹치지 않는다.
- **소스 규칙은 백엔드와 같다.** `*.kt` · `*.kts`에 주석을 쓰지 않는다.

## 대안
- **Compose Multiplatform web (Kotlin/Wasm, 캔버스)**: 화면 코드를 데스크톱 · 모바일과 나눌 수 있다. 대신 브라우저에서 캔버스로 그려 디자인 시스템의 CSS와 웹 컴포넌트를 쓸 수 없고 토큰 값(`tokens.json`)만 가져올 수 있다. 캔버스라 공개 화면인 상품 목록 · 상세가 검색 엔진에 읽히지 않는다. 웹 타깃은 1.9.0에서 Beta가 됐고, Stable이 됐다는 자료와 한글 IME의 지금 상태를 확인하지 못했다.
- **Kotlin/Wasm + DOM**: DOM을 쓰므로 디자인 시스템은 그대로 쓸 수 있다. 대신 `kotlinx-browser`가 experimental이고, Wasm의 JS interop은 넘길 수 있는 타입이 제한돼 `<ds-grid>`에 배열 · 객체(열 정의 · 행 · 렌더 함수)를 넘기기 번거롭다. 이 규모의 화면에서 Kotlin/JS보다 얻는 것이 없다.
- **React + Vite**: 디자인 시스템을 npm으로 바로 받고 자료가 많다. 대신 화면 뒤의 로직을 TypeScript로 다시 쓰게 되어, 로직까지 Kotlin으로 쓰려는 목적과 맞지 않는다.
- **백엔드 `libs/contracts`를 KMP로 바꿔 클라이언트와 공유한다**: 계약 값이 한 곳에 모인다. 대신 백엔드 모듈이 KMP 플러그인과 Jackson 분리를 떠안고, 루트 빌드와 독립 빌드를 잇는 복합 빌드가 필요하다. 클라이언트가 쓰는 계약은 HTTP 경로 · 에러코드 · enum 이름 정도라 다시 적는 비용이 작다. 콘솔이 gateway에 붙으며 다시 적는 양이 늘어 [ADR-0015](0015-shared-api-contract-source.md)가 이 문제를 다시 보았고, KMP 모듈 · 복합 빌드 대신 소스 폴더 하나를 두 빌드가 각자 컴파일하는 길을 골랐다.
- **거래소 화면의 배치(어두운 바탕 · compact 밀도 · 표 중심)**: 숫자가 많은 표를 한 화면에 많이 담는다. 대신 이 콘솔의 중심은 상품을 고르고 담는 화면이라 카드와 여백이 필요하다. 표는 관리자 화면의 평평한 목록에만 쓴다.
- **Kotlin Multiplatform JS + Compose HTML (채택)**: DOM에 그려 디자인 시스템을 그대로 쓰고, 한글 입력 · 접근성 · 검색 노출이 브라우저 기본 동작이다. 대신 Compose HTML은 새 기능이 더해지지 않는 라이브러리이고, 화면 코드를 다른 플랫폼과 나눌 수 없다 (공유는 `core` · `demo`까지다).

## 결과
- 계약 값이 서버(`libs/contracts` · F001)와 클라이언트(`client/contract`) 두 곳에 있다. F001이 정본이고, 바꿀 때 둘 다 고친다.
- 더미 백엔드와 백엔드가 같은 규칙을 두 번 구현한다. 규칙이 바뀌면 둘 다 고쳐야 하고, 어긋나면 화면에서 본 동작과 실제가 달라진다. gateway에 붙인 뒤에는 더미를 데모 전용으로만 남긴다.
- 응답 본문의 모양은 F001이 요지만 정했다. `core`의 화면 모델은 서버 응답이 정해질 때까지 클라이언트의 가정이고, HTTP 구현을 만들 때 서버에 맞춘다.
- 디자인 시스템 생성물과 Pretendard(woff2 92개, 약 3MB)가 저장소에 들어온다. 버전을 올릴 때는 패키지를 다시 받아 덮어쓰고 `ds/VERSION`을 고친다.
- 클라이언트 빌드는 Node · webpack을 Gradle이 내려받아 쓴다. 잠금 파일 `client/kotlin-js-store/yarn.lock`을 커밋한다.
- 새 플랫폼 앱(Android · 데스크톱)은 `client/<platform>` 모듈로 더하고 `core` · `demo`를 쓴다. `KeyValueStore` · `EpochClock`을 구현하고 화면만 새로 만든다.
- 루트 빌드(`./gradlew build`)는 `client/`를 빌드하지 않는다. 클라이언트의 확인은 `client/`에서 따로 돌린다.

## 되돌리는 조건
- Compose HTML이 쓰는 Kotlin · Compose 컴파일러 버전을 더 따라오지 못할 때
- 화면을 Android · 데스크톱과 한 코드로 나눠야 할 때 (Compose Multiplatform web의 한글 입력 · 접근성 · 디자인 시스템 사용을 다시 본다)
