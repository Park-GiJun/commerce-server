# M4-01. 골격: `client/` 독립 빌드 · 모듈 넷 · 상단 바 셸

> 근거: [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [F001 §2 · §3 · §5 · §6 · §7](../../design/F001-core-commerce-loop.md). 선행: M4-00.
> 끝나면: `client/`가 따로 빌드되고, 개발 서버에서 다크 테마 · 상단 바 · `<ds-grid>`가 디자인 시스템과 함께 그려진다.

## 단계

- [x] 1. `client/` 독립 빌드: `settings.gradle.kts` · wrapper(루트와 같은 Gradle 9.9.3) · `gradle/libs.versions.toml` · `kotlin-js-store/yarn.lock`. 모듈 `contract` · `core` · `demo`(js + jvm) · `web`(js) (Claude)
- [x] 2. `contract`: F001 §6의 경로(`ApiPaths` · `AdminApiPaths`) · 쿼리 · 헤더 · 에러코드, §3 · §5 · §7의 와이어 enum 아홉, §2 · §3의 규칙 값과 ID 형식(`CommerceRules`) + 테스트 (Claude)
- [x] 3. `core`: `CommerceApi` 포트 · `ApiException`, `KeyValueStore` · `EpochClock`, `Load`, `Route` · `MenuItem`, `SessionStore` · `ThemeStore`, `ErrorText`, `Format`, 화면 모델, `ExactMath` + 테스트 (Claude)
- [x] 4. `demo`: `DemoCommerceApi`(빈 목록, 상품 조회는 `PRODUCT_NOT_FOUND`) + 테스트 (Claude)
- [x] 5. `web`: 상단 바 셸(768px 이하 접는 메뉴), 라우터, 화면 자리 여섯(상품 목록 · 상세 · 장바구니 · 주문 내역 · 로그인 · 관리자), 브라우저 어댑터, 상품 목록의 `<ds-grid>` (Claude)
- [x] 6. 디자인 시스템 0.3.0 생성물을 `web/src/jsMain/resources/ds` · `fonts`에 복사, `ds/VERSION` (Claude)
- [x] 7. `styles.css`의 앱 변수 `--cm-*`, brand 토큰을 강조색으로 다시 가리키는 `accent-brand.css` (Claude)
- [x] 8. 루트 `.gitignore`에 `client/`의 빌드 산출물, `client/README.md` (Claude)

## 확인 기준

- `client/`에서 `./gradlew allTests`와 `./gradlew :web:jsBrowserDistribution`이 통과한다.
- 개발 서버(`http://localhost:19630`)의 첫 화면이 다크 테마 · 상단 바 · `<ds-grid>`로 그려지고 브라우저 콘솔에 오류가 없다.
- 루트 `./gradlew help`가 `client/` 때문에 깨지지 않는다.

## 기록

- **버전.** trading-server `client`의 조합(Kotlin 2.3.0 · Compose 1.10.0 · coroutines 1.10.2)으로 먼저 통과시킨 뒤 Kotlin 2.5.0 · Compose 1.13.0 · coroutines 1.11.0으로 올렸다. Compose 1.13.0에서 Gradle 플러그인의 `compose.runtime` · `compose.html.*` 접근자가 deprecated라 버전 카탈로그에 좌표로 적었다. kotlinx-serialization은 아직 쓰는 곳이 없어 넣지 않았다. 더미의 저장본을 만드는 단계 02에서 더한다.
- **디자인 시스템 생성물은 레지스트리의 0.3.0 패키지에서 꺼냈다** (`npm pack`). lab-server 저장소의 `design-system/dist`는 0.3.0 뒤에 아이콘이 더해져 `icons/sprite.svg` · `icons.json`이 패키지와 다르다. `tokens.css` · `components.css` · `elements.js`는 같다.
- **확인한 것** (2026-12-07, JDK 25, Windows):
  - `allTests`: 42건 통과 (`contract` 6 · `core` 13 · `demo` 2, 각각 jvm과 js).
  - `:web:jsBrowserDistribution`: 통과. `commerce-console.js` 약 606KB.
  - 개발 서버 + 헤드리스 Chrome: 다크 테마(`data-theme="dark"`), 본문 `data-density="compact"`, 상단 바, `<ds-grid>`(머리글 넷 + 빈 목록 문구), Pretendard 로드, 390px에서 메뉴 버튼과 접는 메뉴, 밝은 테마 전환, 로그인이 필요한 화면의 막기, 없는 주소, 더미 로그인 뒤 관리자 화면. 콘솔 오류 · 실패한 요청 0건.
  - 화면: [데스크톱 dark](01-scaffold/products-desktop-dark.png) · [데스크톱 light](01-scaffold/products-desktop-light.png) · [모바일 메뉴](01-scaffold/products-mobile-menu.png).
- **확인하지 못한 것**: 실제 브라우저에서 손으로 하는 키보드 탐색, Safari · Firefox, 행이 있는 `<ds-grid>`(더미가 비어 있다. 단계 02 뒤에 본다).
- **기본 테마는 시스템 설정을 따르지 않는다.** dark로 고정이고 고른 값만 남긴다. 그래서 `prefers-color-scheme`을 읽는 어댑터는 만들지 않았다.
- **`contract`에 넣지 않은 것**: F001 §6이 status만 정한 오류 넷의 코드 이름, 401 · 403의 코드, 토큰을 싣는 요청 헤더. F001에 생기면 더한다.
- **`core`의 화면 모델은 가정이다.** F001 §6은 응답의 요지만 적었다. `CommerceApi`는 조회 다섯(분류 · 상품 목록 · 상품 · 장바구니 · 주문 목록)뿐이고 단계 02~05에서 넓힌다.
- **관리자 메뉴는 로그인한 누구에게나 보인다.** 더미 세션에 역할이 없다. 역할 구분은 단계 05 · 06에서 한다.
- **앱 아이콘이 없다.** `index.html`은 빈 favicon(`data:,`)을 걸어 404만 막았다.
- **`deploy/deploy.sh`의 `changed`**: `client/` 파일은 백엔드 대상을 고르지 않는다 (`--dry-run --files-from`으로 확인, "배포할 것이 없다"). 대신 `*.md`를 뺀 파일마다 "배포 대상을 정하지 못한 파일이다" 경고가 한 줄씩 나온다. 스크립트는 고치지 않았다. 단계 07에서 콘솔 대상을 더할 때 함께 정리한다.
