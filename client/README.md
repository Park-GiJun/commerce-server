# commerce-client

모의 커머스 콘솔. Kotlin Multiplatform이고 루트 Gradle 빌드와 따로 도는 독립 빌드다 ([ADR-0011](../docs/adr/0011-console-client-kmp-compose-html.md)). 계획과 진행 상황은 [M4](../docs/plan/M4-console.md)다.
앱은 웹 콘솔(`web`) 하나이고 백엔드에 붙지 않는다. 더미 백엔드(`DemoCommerceApi`)가 시드 데이터 위에서 F001 §2의 판매 규칙을 지키며 돈다. 화면은 아직 상품 목록 · 상세만 더미를 읽는다.

## 실행

`client/`에서 돌린다. JDK 25가 필요하다 (`JAVA_HOME`).

```
./gradlew :web:jsBrowserDevelopmentRun --continuous   # http://localhost:19630
./gradlew allTests                                    # contract · core · demo 의 jvmTest + jsNodeTest
./gradlew :web:jsBrowserDistribution                  # web/build/dist/js/productionExecutable
```

Kotlin · Compose 버전을 바꾸면 `./gradlew kotlinUpgradeYarnLock`으로 `kotlin-js-store/yarn.lock`을 다시 만들어 함께 커밋한다.

## 모듈

의존은 위에서 아래로만 흐른다. `web` → `demo` → `core` → `contract`.

| 모듈 | 타깃 | 담는 것 |
|---|---|---|
| `contract` | js · jvm | 서버 계약을 옮긴 상수. API 경로 · 쿼리 · 헤더(`ApiPaths` · `AdminApiPaths` · `ApiQuery` · `ApiHeaders`), 에러코드(`ApiErrorCode`), 와이어 enum(`UserRole` · `ProductStatus` · `CategoryStatus` · `OrderStatus` · `PaymentStatus` · `ShipmentStatus` · `ReservationRejectReason` · `PaymentDeclineReason` · `CancelReason`), 판매 규칙 값과 ID 형식(`CommerceRules`). F001과 같은 철자다 |
| `core` | js · jvm | 화면 모델, 넘침을 막는 계산(`ExactMath`), 규칙의 순수 함수(`rule`: `OrderAmounts` · `CartRules` · `PaymentWindow` · `CardNumber`), 포맷, 라우트, 화면 문구(`ErrorText`), `CommerceApi` 포트와 `ApiException`, 플랫폼 포트(`KeyValueStore` · `EpochClock`), 공통 상태(`SessionStore` · `ThemeStore`, `StateFlow`), 불러오기 상태 `Load`, 저장 키 `StorageKeys` |
| `demo` | js · jvm | `CommerceApi`의 더미 구현 `DemoCommerceApi`. 상태(`DemoState`) · 저장본(`DemoStore`) · 시드(`DemoSeed`)와 분류 · 상품 · 재고 · 장바구니 · 주문 · 결제 · 배송의 순수 로직. 아래 "더미 백엔드" |
| `web` | js | 브라우저 콘솔. Compose HTML 화면(`page`), 디자인 시스템 부품(`ui`), 브라우저 어댑터(`platform`: `localStorage` · `Date.now()`), 정적 자원 |

공통 모듈이 jvm으로도 컴파일되므로 `kotlinx.browser` · `kotlin.js.*` · `java.*`를 `contract` · `core` · `demo`에 쓰면 빌드가 깨진다.

## 화면 (`web`)

| 주소 | 화면 | 로그인 | 지금 |
|---|---|---|---|
| `/` | 상품 목록 | 없어도 됨 | `<ds-grid>`에 시드의 공개 상품 |
| `/products/{productId}` | 상품 상세 | 없어도 됨 | 이름 · 가격 · 설명 |
| `/cart` | 장바구니 | 필요 | 자리만 |
| `/orders` | 주문 내역 | 필요 | 자리만 |
| `/admin` | 관리자 | 필요 | 자리만. 역할(`ADMIN`) 구분은 아직 없다 |
| `/login` | 로그인 (더미) | - | 이메일 형식만 본다 |

로그인은 형식만 보는 더미이고 `localStorage`의 `commerce-demo-user`에 이메일을 둔다. 테마는 `commerce-theme`, 더미 백엔드의 저장본은 `commerce-demo-state`에 둔다.

## 더미 백엔드 (`demo`)

`DemoCommerceApi(storage, clock, reservationDelayMillis) { 로그인한 이메일 }`이 `CommerceApi` 전체(F001 §6의 공개 · 관리자 API)를 구현한다. 규칙과 테스트의 짝, 더미가 정한 가정은 [M4-02](../docs/plan/M4/02-demo-backend.md)다.

- **상태는 한 덩어리다.** `DemoState`를 바꿀 때마다 JSON으로 `KeyValueStore`에 통째로 쓴다. 로직은 `DemoState`를 받아 새 `DemoState`를 돌려주는 순수 함수라, 거절된 요청은 아무것도 바꾸지 않는다.
- **시간은 `EpochClock`만 본다.** 타이머가 없다. 호출마다 먼저 밀린 일을 시각 순으로 처리한다: 접수 뒤 지연(기본 1.5초)이 지난 `PENDING` 주문의 재고 예약, 결제 시한 + 유예가 지난 주문의 만료.
- **주문은 `PENDING`으로 접수된다.** 다시 조회하면 `AWAITING_PAYMENT` 또는 `REJECTED`다. 결제가 승인되면 같은 호출에서 `PAID` · 배송 `READY`가 된다.
- **시드**: 분류 22개(비활성 3), 상품 32개(공개 31). 재고 0인 `P0004`는 주문이 거절되고, 카드 끝자리 `0000` · `9999`는 결제가 거절된다.
- 저장본을 지우려면 `localStorage`의 `commerce-demo-state`를 지운다. 코드에서는 `Backend.resetDemo()`.

## 구조

| 위치 | 담는 것 |
|---|---|
| `web/.../Backend` · `Session` · `Theme` · `Router` | `core` · `demo`의 공통 상태를 Compose 상태로 옮겨 화면에 내주는 얇은 껍데기. 화면은 `Backend.api`(`CommerceApi`)만 부른다 |
| `web/.../ui` | 디자인 시스템을 감싼 공통 부품 (`Shell`(상단 바), `DsGrid`, `Button`, `Card`, `StateBlock`, `Icon`) |
| `web/.../page` | 화면 |
| `web/src/jsMain/resources/ds` · `fonts` | `@gijunpark/design-system` 0.3.0 생성물 (`ds/VERSION`). 직접 고치지 않는다 |
| `web/src/jsMain/resources/styles.css` | 화면 CSS와 앱 변수 `--cm-*` |
| `web/src/jsMain/resources/accent-brand.css` | 디자인 시스템의 brand 토큰을 강조색으로 다시 가리킨다 (아래 "강조색") |

## 디자인

- 배치와 밀도는 거래소 화면(바이낸스 웹)을 참고했다: 어두운 바탕, 상단 바 하나, 촘촘한 본문. 색 · 로고 · 글꼴은 가져오지 않고 디자인 시스템 것을 쓴다.
- 기본 테마는 dark다. 시스템 설정을 따르지 않는다. 상단 바의 버튼으로 바꾸면 그 선택을 남긴다. `index.html`의 스크립트가 첫 그리기 전에 남긴 테마를 맞춘다.
- 본문(`<main>`)의 밀도는 compact다 (`data-density="compact"`). 상단 바는 기본 밀도다.
- 셸은 상단 바다 (`--ds-shell-header-height`). 768px 이하에서는 메뉴를 접고 상단 바의 버튼으로 편다.

### 강조색

- 강조색은 앱 변수 `--cm-accent*`이고 `styles.css` 맨 위에서 디자인 시스템의 `--ds-color-status-warning-*`를 가리킨다. 상단 바의 상표 그림과 지금 메뉴 표시가 이 변수를 쓴다.
- `accent-brand.css`는 디자인 시스템의 brand 토큰 여섯(`--ds-color-brand-*`)을 `--cm-accent*`로 다시 가리킨다. 기본 버튼 · 탭 표시 · 체크박스처럼 brand 토큰을 쓰는 부품이 모두 강조색이 된다.
- 버튼을 디자인 시스템의 brand 색으로 되돌리려면 `index.html`에서 `accent-brand.css`를 부르는 줄과 그 파일을 지운다. 다른 파일은 고치지 않는다.

## 디자인 시스템 버전 올리기

```
npm pack @gijunpark/design-system@<버전> --registry https://git.gijun.net/api/packages/gijunpark/npm/
tar xzf gijunpark-design-system-<버전>.tgz
```

`package/dist/tokens.css` · `components.css` · `elements.js`를 `web/src/jsMain/resources/ds/`에, `package/dist/icons/`의 `LICENSE-lucide` · `icons.css` · `icons.json` · `sprite.svg`를 `ds/icons/`에, `package/fonts/pretendard/`의 내용을 `fonts/`에 덮어쓰고 `ds/VERSION`을 고친다.

## 규칙

- 화면 CSS(`styles.css`)는 `--ds-*` 토큰만 쓴다. 숫자 색 · hex를 직접 쓰지 않는다. 앱 변수는 `--cm-*`이고 기존 토큰을 가리키기만 한다.
- 서버 계약 값(경로 · 에러코드 · enum 이름)은 `contract`에만 적는다. 화면 코드에 문자열로 쓰지 않는다. 바뀌면 F001을 먼저 고친다. F001에 없는 값은 넣지 않는다.
- 화면 문구(에러 · 라벨)는 `core`의 `text`에 둔다. 저장 키는 `StorageKeys`에 둔다. `index.html`의 테마 스크립트만 `commerce-theme`을 직접 쓴다.
- 금액 · 수량은 `Long`이다. 곱셈 · 덧셈은 `ExactMath`로 한다. `<ds-grid>`에는 포맷한 글자나 숫자로 바꿔 넘긴다.
- `<ds-grid>`의 `render`는 HTML을 돌려준다. 사용자 입력에서 온 글자는 `escapeHtml`을 거친다.
- 소스(`*.kt` · `*.kts`)에 주석을 쓰지 않는다.
