# commerce-client

모의 커머스 콘솔. 가게는 게이밍 주변기기 브랜드 "Takt"(탁트)의 직영 가게다. Kotlin Multiplatform이고 루트 Gradle 빌드와 따로 도는 독립 빌드다 ([ADR-0011](../docs/adr/0011-console-client-kmp-compose-html.md)). 계획과 진행 상황은 [M4](../docs/plan/M4-console.md)다.
앱은 웹 콘솔(`web`) 하나이고 기본은 백엔드에 붙지 않는다 (gateway 모드는 아래 "실행"). 더미 백엔드(`DemoCommerceApi`)가 시드 데이터 위에서 F001 §2의 판매 규칙을 지키며 돈다. 구매자 화면(분류 · 상품 목록 · 상세 · 장바구니 · 주문서 · 결제 · 주문 내역 · 배송 조회)이 더미 위에서 한 바퀴 돈다 ([M4-03](../docs/plan/M4/03-buyer-catalog-cart.md) · [M4-04](../docs/plan/M4/04-order-flow.md)).

## 실행

`client/`에서 돌린다. JDK 25가 필요하다 (`JAVA_HOME`).

```
./gradlew :web:jsBrowserDevelopmentRun --continuous   # http://localhost:19630
./gradlew allTests                                    # contract · core · demo 의 jvmTest + jsNodeTest, web 의 checkStructure
./gradlew :web:jsBrowserDistribution                  # web/build/dist/js/productionExecutable
```

개발 서버는 `/api`를 gateway(`COMMERCE_GATEWAY_URL`, 기본 `http://localhost:19600`)로, `/images/uploads`를 로컬 이미지 저장소(`COMMERCE_IMAGES_URL`, 기본 `http://127.0.0.1:19641`)로 넘긴다.

백엔드 모드는 셋이다: `demo`(전부 더미, 개발 서버의 기본), `gateway`(전부 gateway), `mixed`(분류 · 상품 조회와 이벤트 · 기획전의 공개 조회는 gateway, 나머지는 더미. 운영 콘솔의 기본). 페이지의 기본값은 `index.html`의 `<meta name="commerce-backend">`이고 콘솔 이미지를 빌드할 때 `BACKEND_DEFAULT`로 바꾼다 (`client/Dockerfile`, 배포는 [deploy/README.md](../deploy/README.md) · [M4-07](../docs/plan/M4/07-deploy.md)).

기본은 더미 백엔드다. gateway에 붙이려면 주소에 `?backend=gateway`를 붙여 연다 (<http://localhost:19630/?backend=gateway>). 고른 값은 `localStorage`의 `commerce-backend`에 남고 `?backend=demo`로 돌아간다. 개발 서버가 `/api`를 gateway(`http://localhost:19600`, env `COMMERCE_GATEWAY_URL`)로 넘긴다. 지금 gateway 모드에서 되는 것은 분류와 상품 조회뿐이고 나머지는 "아직 gateway에 연결되지 않은 기능입니다"로 답한다. 백엔드를 띄우는 순서는 [M4-06](../docs/plan/M4/06-gateway.md)에 있다.

Kotlin · Compose 버전을 바꾸면 `./gradlew kotlinUpgradeYarnLock`으로 `kotlin-js-store/yarn.lock`을 다시 만들어 함께 커밋한다.

## 모듈

의존은 위에서 아래로만 흐른다. `web` → `demo` → `core` → `contract`.

| 모듈 | 타깃 | 담는 것 |
|---|---|---|
| `contract` | js · jvm | 서버 계약을 옮긴 상수. API 경로 · 쿼리 · 헤더(`ApiPaths` · `AdminApiPaths` · `ApiQuery` · `ApiHeaders`), 에러코드(`ApiErrorCode`), 와이어 enum(`UserRole` · `ProductSort` · `ProductStatus` · `CategoryStatus` · `OrderStatus` · `PaymentStatus` · `ShipmentStatus` · `ReservationRejectReason` · `PaymentDeclineReason` · `CancelReason`), 판매 규칙 값과 ID 형식(`CommerceRules`). F001과 같은 철자다 |
| `core` | js · jvm | 화면 모델, 넘침을 막는 계산(`ExactMath`), 규칙의 순수 함수(`rule`: `OrderAmounts` · `CartRules` · `PaymentWindow` · `CardNumber` · `OrderRules` · `OrderProgress` · `AddressRules` · `MainDisplay` · `EmailRules` · `PasswordRules` · `OrderPages` · `Tally` · `SupportRules` · `ProductList`), 포맷, 라우트와 목록 주소의 `q` · `sort`(`ListParams`) · `status`(`OrderListParams`) · 자주 묻는 질문의 `category` · `q`(`FaqParams`) · 순위의 `kind`(`RankingParams`) · 로그인 뒤 돌아갈 곳 `next`(`LoginReturn`), 분류 트리 읽기(`CategoryTree`), 화면 문구(`ErrorText` · `ShellText` · `ShopText` · `DisplayText` · `SalesText` · `ProductSortText` · `OrderText` · `PaymentText` · `ShipmentText` · `CheckoutText` · `SupportText` · `GatewayText` · `AuthText` · `MeText` · `PolicyText` · `CartText` · `AdminText` · `AdminLabelText` · `OverviewText`, 화면 제목 · 메뉴 이름 `NavText`, 영역을 가리지 않는 낱말 `UiText`), `CommerceApi` · `DisplayApi` · `SupportApi` 포트와 `ApiException`, 플랫폼 포트(`KeyValueStore` · `EpochClock`), 공통 상태(`SessionStore` · `ThemeStore`, `StateFlow`), 불러오기 상태 `Load`, 저장 키 `StorageKeys` |
| `demo` | js · jvm | `CommerceApi`의 더미 구현 `DemoCommerceApi`. 상태(`DemoState`) · 저장본(`DemoStore`) · 시드(`DemoSeed` · 생성물 `SeedCatalog`)와 분류 · 상품 · 상품 찾기(검색 · 정렬 · 커서 페이지) · 재고 · 장바구니 · 주문 · 결제 · 배송 · 관리자 목록의 순수 로직, 더미 계정의 가입과 역할(`DemoAccounts`), 고객 지원의 더미 `DemoSupportApi`와 글(`DemoSupportSeed`). 아래 "더미 백엔드" |
| `web` | js | 브라우저 콘솔. Compose HTML 화면(`feature`), 셸(`shell`), 디자인 시스템 부품(`ui`), 공통 상태의 껍데기(`app`), 브라우저 어댑터(`platform`: `localStorage` · `Date.now()`), 정적 자원. 아래 "구조" |

공통 모듈이 jvm으로도 컴파일되므로 `kotlinx.browser` · `kotlin.js.*` · `java.*`를 `contract` · `core` · `demo`에 쓰면 빌드가 깨진다.

## 화면 (`web`)

| 주소 | 화면 | 로그인 | 지금 |
|---|---|---|---|
| `/` | 메인 (전시) | 없어도 됨 | 이벤트 띠 → 배너(앞 · 뒤 버튼) → 분류 바로가기 → 기획전(제목 탭으로 하나만 펴 보인다. 앞 상품 4개) → 실시간랭킹(최근 1시간) → 맞춤상품(로그인한 회원만). 인기상품(최근 7일)은 본문이 아니라 상단 분류 줄의 순위 띠다 (아래 "디자인"). 영역마다 따로 부르고, 빈 영역은 숨긴다. 기획전 · 실시간랭킹 · 맞춤상품의 "더 보기"가 모아 보기 화면으로 간다 |
| `/products` | 전체 상품 | 없어도 됨 | 카드 목록. 검색어 · 정렬 · "더 보기"(20개씩). 상세에 갔다가 돌아오면 늘려 둔 목록이 그대로다 |
| `/rankings` | 상품 순위 | 없어도 됨 | 인기상품(최근 7일) · 실시간랭킹(최근 1시간)을 칩(`?kind=`, 인기상품이 기본이라 주소에 적지 않는다)으로 바꾼다. 50위까지이고 "더 보기"는 없다 (F002 §2). 메인의 실시간랭킹과 순위 띠의 패널에서 들어온다 |
| `/exhibitions` | 이벤트 · 기획전 모아 보기 | 없어도 됨 | 노출 중인 배너와 기획전 전부(공개 조회의 상한인 각 5건까지). 기획전은 앞 상품 4개와 상세로 가는 버튼 |
| `/exhibitions/{exhibitionId}` | 기획전 상세 | 없어도 됨 | 기획전의 설명 · 기간 · 상품 전체. 노출 중이 아니면 안내가 나온다 |
| `/categories/{categoryId}` | 분류의 상품 | 없어도 됨 | 그 분류와 아래 분류의 상품. 빵부스러기 · 옆 메뉴 · 좁히기 칩 |
| `/products/{productId}` | 상품 상세 | 없어도 됨 | 대표 이미지, 이름 아래의 가격 · 배송비, 구매 상자(수량 · 상품 금액 · 장바구니 담기). 없는 상품이면 안내와 "전체 상품" 버튼이 나온다 |
| `/recommendations` | 맞춤상품 | 필요 | 50개까지. 제목 아래에 고른 근거(`basis`)를 적는다 |
| `/cart` | 장바구니 | 필요 | 줄마다 수량 바꾸기 · 빼기(토스트의 "되돌리기"로 같은 수량을 다시 담는다), 상품 금액 · 배송비 · 결제 금액, 주문하기 |
| `/checkout` | 주문서 | 필요 | 배송지(받는 사람 1~50자 · 연락처 숫자와 하이픈 9~13자 · 주소 1~200자), 주문 상품, 결제 금액. 내면 주문 상세로 간다 |
| `/orders` | 주문 내역 | 필요 | 최근 주문부터 20건씩 "더 보기", 상태 필터(`?status=`) |
| `/orders/{orderId}` | 주문 상세 | 필요 | 진행 단계, 상태 안내, 결제 시한과 남은 시간, 카드 결제(거절 뒤 다시), 결제 전 취소, 배송 조회, 결제 내역. 거절된 주문의 모자란 상품, 취소 · 만료 뒤에 승인된 결제의 안내 |
| `/me` | 내 정보 | 필요 | 회원 정보(이메일 · 역할), 주문 상태별 바로 가기, 최근 주문 3건, 로그아웃. 회원 정보 수정 · 탈퇴 · 비밀번호 변경은 없다 (F001 §11). 상단 바의 이메일로, 1024px 이하에서는 접은 메뉴로 들어온다 |
| `/admin` | 관리자 · 현황 | 관리자 | 출고를 기다리는 배송 · 공개 전 상품 · 재고가 없는 상품 · 노출 중인 이벤트 · 기획전의 건수와 그 섹션으로 가는 카드. 있는 목록 조회만 조합하고, 다 세지 못했으면 "50건 이상"처럼 적고 어디까지 셌는지 밝힌다 |
| `/admin/categories` | 관리자 · 분류 | 관리자 | 분류의 나무 목록(대분류마다 묶음 하나, 그 안에 중 · 소분류). 대 · 중 · 소분류 만들기, 이름 변경, 비활성화. 비활성 분류도 보인다 |
| `/admin/products` | 관리자 · 상품 | 관리자 | 공개 전을 포함한 상품 표(`?status=`, 20건씩 "더 보기"). 등록(대표 이미지 파일 올리기 또는 주소), 공개 |
| `/admin/inventory` | 관리자 · 재고 | 관리자 | 공개한 상품의 가용 · 예약 재고 표. 입고 |
| `/admin/shipments` | 관리자 · 배송 | 관리자 | 모든 회원의 배송 표(`?status=`). 출고(송장 번호, 확인 창을 거친다), 배송 완료. 768px 이하에서는 배송 생성 · 연락처 열을 뺀다 |
| `/admin/promotions` | 관리자 · 이벤트 | 관리자 | 알림 띠 · 배너의 표(`?status=`). 초안으로 만들기, 공개, 종료(초안은 버리기). 고치는 기능은 없다 |
| `/admin/exhibitions` | 관리자 · 기획전 | 관리자 | 기획전의 표(`?status=`)와 상품 보기. 상품을 골라 순서를 정해 초안으로 만들기, 공개, 종료 |
| `/signup` | 회원 가입 (더미) | - | 이메일 · 비밀번호의 형식만 본다. 이미 가입한 이메일이면 거절한다. 가입하면 이메일을 채운 로그인 화면으로 간다 |
| `/login` | 로그인 (더미) | - | 이메일 · 비밀번호의 형식만 본다. 가입하지 않은 이메일도 받는다. `admin@example.com`이면 관리자다 |
| `/support` | 고객센터 | 없어도 됨 | 바로 가기(주문 내역 · 배송 조회, 자주 묻는 질문, 공지사항), 가장 많이 묻는 질문 5개, 최근 공지 4개, 문의 안내(가상의 운영 시간 · 연락처). 문의를 쓰는 기능은 없다 |
| `/notices` | 공지사항 | 없어도 됨 | 분류 꼬리표 · 제목 · 날짜의 목록. 중요 공지가 먼저, 그다음 최근 것부터 |
| `/notices/{noticeId}` | 공지 상세 | 없어도 됨 | 제목 · 분류 · 날짜 · 본문. 없는 번호면 안내가 나온다 |
| `/faq` | 자주 묻는 질문 | 없어도 됨 | 분류 칩(`?category=`)과 찾기(`?q=`, 질문 · 답에서 낱말이 모두 든 것), 펼치는 질문 목록 |
| `/terms` · `/privacy` | 이용약관 · 개인정보 안내 | 없어도 됨 | 고정된 글(`PolicyText`). 실제 가게가 아니라는 것과, 이 브라우저에 남는 것 · 남기지 않는 것 · 서버로 가는 것. 꼬리말과 가입 화면에서 들어온다 |

목록 주소의 `?q=` · `?sort=`가 검색어와 정렬이다 (`sort`는 `LATEST`가 기본이라 주소에 적지 않는다). 상단 바의 검색창은 전체 상품에서 찾고, 옆 메뉴 · 칩으로 분류를 바꾸면 검색어와 정렬이 따라간다. 로그인이 필요한 일을 누르면 로그인 화면(`/login?next=<보던 주소>`)으로 갔다가 보던 주소로 돌아온다. 돌아갈 곳이 주소에 있어 새로 고쳐도 남고, 돌아올 때 기록의 로그인 화면을 그 주소로 바꿔(`replaceState`) 뒤로 가기가 로그인 화면으로 가지 않는다. `next`는 `/`로 시작하는 콘솔 안의 경로만 받고, 로그인과 가입 화면을 오가도 남는다 (`LoginReturn`). 고객센터 · 공지사항 · 자주 묻는 질문은 꼬리말의 링크로 들어간다. 주문 내역 · 관리자의 상품 · 배송 주소의 `?status=`가 상태 필터다.

주문 상세는 `PENDING`이면 재고 예약 결과가 올 때까지, 시한이 지난 결제 대기면 만료될 때까지 다시 조회한다. 카드 번호는 입력 칸에만 있고 응답을 받으면 지운다.

비밀번호는 입력 칸의 상태에만 있다. 저장 · 로그 · 주소에 남기지 않고, 더미는 F001 §3의 형식(8자 이상, UTF-8 72바이트 이하)만 본 뒤 버린다. 공개 주소의 콘솔도 더미로 도므로 가입 · 로그인 화면에 다른 곳에서 쓰는 비밀번호를 넣지 말라고 적는다. 가입한 이메일은 더미의 저장본(`DemoState.signedUpEmails`)에 남아 중복 가입을 막는 데만 쓴다. 가입한 뒤 로그인 화면으로 넘기는 이메일은 주소에 싣지 않고 메모리(`SignedUpEmail`)로 넘긴다. gateway 모드에서 가입 · 내 정보는 연결되지 않았다고 답하고, 로그인은 화면만 도는 더미 그대로다.

로그인은 형식만 보는 더미이고 `localStorage`의 `commerce-demo-user`에 이메일을, `commerce-demo-role`에 역할을 둔다. 역할은 더미가 이메일로 정한다(`DemoAccounts`). 관리자 메뉴는 `ADMIN`에게만 보이고, 회원이 관리자 주소를 열면 안내가 나온다. 테마는 `commerce-theme`, 더미 백엔드의 저장본은 `commerce-demo-state`에 둔다. 브라우저에 저장하는 것을 더하거나 바꾸면 개인정보 안내(`PolicyText.STORED`)도 함께 고친다. 로그인 · 주문이 gateway에 이어지면 `PolicyText`의 "남기지 않는 것" · "서버로 가는 것"을 다시 쓴다.

## 더미 백엔드 (`demo`)

`DemoCommerceApi(storage, clock, reservationDelayMillis) { 로그인한 이메일 }`이 `CommerceApi` 전체(F001 §6의 공개 · 관리자 API)를 구현한다. 규칙과 테스트의 짝, 더미가 정한 가정은 [M4-02](../docs/plan/M4/02-demo-backend.md)다.

- **상태는 한 덩어리다.** `DemoState`를 바꿀 때마다 JSON으로 `KeyValueStore`에 통째로 쓴다. 로직은 `DemoState`를 받아 새 `DemoState`를 돌려주는 순수 함수라, 거절된 요청은 아무것도 바꾸지 않는다.
- **시간은 `EpochClock`만 본다.** 타이머가 없다. 호출마다 먼저 밀린 일을 시각 순으로 처리한다: 접수 뒤 지연(기본 1.5초)이 지난 `PENDING` 주문의 재고 예약, 결제 시한 + 유예가 지난 주문의 만료.
- **주문은 `PENDING`으로 접수된다.** 다시 조회하면 `AWAITING_PAYMENT` 또는 `REJECTED`다. 주문 목록은 접수 시각 내림차순으로 `size`(기본 20)건씩 주고 `cursor`로 잇는다. 거절된 주문은 모자란 상품(`shortages`)을 남기고 주문 상세만 싣는다. 결제가 승인되면 같은 호출에서 `PAID` · 배송 `READY`가 된다.
- **시드**: 게이밍 주변기기 브랜드 Takt의 라인업이다. 분류 38개(대 3 · 중 11 · 소 24), 상품 144개(공개 143). 정본은 저장소의 [`infra/seed/catalog.json`](../infra/seed/README.md)이고 백엔드에 넣는 스크립트(`infra/seed/seed.sh`)와 같은 데이터다. `SeedCatalog.kt`는 그 파일에서 만든 것이라 직접 고치지 않는다. `catalog.json`을 고치면 `./gradlew :demo:generateSeed`로 다시 만들고, 어긋나면 `SeedCatalogFileTest`가 실패한다. 상품은 소분류마다 한 바퀴씩 돌아가며 넣어 최신순 첫 화면에 분류가 섞인다.
- 공개 상품의 `imageUrl`은 `web`의 `/images/products/<slug>.webp`를 가리키고, 한 상품(Takt Coda 그립 테이프)은 이미지가 없다. 재고 0인 상품(Takt Rondo Pro 무선)은 주문이 거절되고, 카드 끝자리 `0000` · `9999`는 결제가 거절된다.
- 규칙 테스트는 가게 데이터가 아니라 테스트 전용 작은 카탈로그(`FixtureCatalog`)에서 돈다. 가게 데이터를 고쳐도 규칙 테스트가 깨지지 않는다. 가게 데이터는 `SeedCatalogTest`가 따로 본다.
- **전시(F002)**: `DemoCommerceApi`는 전시 포트 `DisplayApi`(F002 §6의 공개 · 관리자 API)도 구현한다. 이벤트(문서 · 코드의 "행사" `promotion`) · 기획전은 `DRAFT → PUBLISHED → ENDED`로만 바뀌고, 공개 상태이면서 기간 안일 때만 보인다. 결제가 승인되면 그 주문의 줄이 분 · 시 버킷과 회원의 구매 이력에 들어가고, 실시간랭킹(분 버킷 60개) · 인기상품(시 버킷 168개) · 맞춤상품이 거기서 나온다. 전시 시드(`DemoDisplaySeed`)는 기획전 일곱(노출 중 넷 · 시작 전 둘 · 초안 하나) · 배너 넷 · 띠 둘 · 지난 7일의 판매다. 배너 그림은 `web`의 `images/banners/<이름>.webp`(1280×448)다. 시드의 내용이나 저장본의 모양을 바꾸면 `DemoState.VERSION`을 올려 브라우저의 옛 저장본을 버린다. 버전은 `DemoStore`가 저장본의 `version` 칸에 항상 적고, 읽을 때 그 칸이 지금 값과 같을 때만 받는다(칸이 없는 저장본도 버린다). 규칙과 테스트의 짝은 [M4-08](../docs/plan/M4/08-main-display.md)이다. `mixed` 모드에서는 이벤트(띠 · 배너)와 기획전(목록 · 상세)을 gateway로 `display-service`에서 읽고(`GatewayDisplayApi`), 순위 · 맞춤상품은 더미에서 읽는다(`MixedDisplayApi`). 관리자의 이벤트 · 기획전은 `demo` 모드에서만 열리고(`Backend.DISPLAY_ADMIN`) 그 밖의 모드에서는 안내를 놓는다. 관리자 로그인이 gateway에 연결될 때까지 운영의 내용은 `infra/seed/display.sh`로 넣는다 ([infra/seed/README.md](../infra/seed/README.md), [M5-10](../docs/plan/M5/10-verify.md)). gateway 모드에서는 메인 · 순위 · 맞춤상품 · 이벤트와 기획전 모아 보기 · 기획전 상세도 안내를 놓고, 메인의 안내에서 전체 상품(`/products`)과 분류로 간다.
- **고객 지원(공지사항 · 자주 묻는 질문)**: 포트는 `SupportApi`(`notices` · `notice` · `faqs`)이고 구현은 `DemoSupportApi` 하나다. 글은 고정 시드 `DemoSupportSeed`(공지 7 · 질문 24)이고 `DemoState`에 넣지 않아 저장본의 `version`과 무관하다. 이 영역을 가진 백엔드가 없어 **모드와 무관하게**(`demo` · `mixed` · `gateway`) 같은 글을 보여 준다. 글에 나오는 배송비 · 무료 배송 기준 · 결제 시한 · 유예 · 모의 결제의 카드 끝자리 · 장바구니 한도는 `CommerceRules`의 값으로 적는다. 글은 가게가 실제로 하는 것(F001 §2)과 맞아야 하고, 판매 규칙이 바뀌면 함께 고친다. 실제로 있는 것처럼 보이는 전화번호 · 주소 · 링크는 적지 않는다 (`SupportSeedTest`). 기록은 [M4-14](../docs/plan/M4/14-support-pages.md)이다.
- **관리자 호출은 `ADMIN`만 받는다.** 아니면 403이다. 관리자의 상품 · 배송 목록은 생성 내림차순이고 `status` · `size` · `cursor`를 받는다.
- **상품 이미지 올리기(ADR-0013)**: `uploadProductImage`는 형식(JPEG · PNG · WebP, 앞 바이트로 판정)과 크기(2MiB까지)를 보고 `/images/uploads/<UUID>.<확장자>`를 돌려준다. 그림은 `localStorage`의 `commerce-demo-upload:<주소>`에 두고, `web`의 `Backend.imageSrc`가 object URL로 바꿔 보여 준다. 규칙과 가정은 [M4-10](../docs/plan/M4/10-product-image-upload.md)이다.
- 저장본을 지우려면 `localStorage`의 `commerce-demo-state`를 지운다. 코드에서는 `Backend.resetDemo()`.

## 콘솔만의 용어

F001 · F002의 용어집에 없고 콘솔에만 있는 말이다. 백엔드로 옮기게 되면 설계 문서의 용어집에 먼저 올린다.

| 용어 | 코드 | 뜻 |
|---|---|---|
| 고객 지원 | `support` | 공지사항 · 자주 묻는 질문 · 고객센터를 묶어 부르는 말. 포트 `SupportApi`, 영역 `feature/support` |
| 공지사항 · 공지 | `notice` | 가게가 올리는 소식 한 건. 번호(`noticeId`, `N` + 숫자 네 자리 이상) · 분류 · 제목 · 본문 문단 · 올린 시각 · 중요 여부 |
| 공지 분류 | `NoticeCategory` | 안내(`SERVICE`) · 주문 · 결제(`ORDER`) · 배송(`SHIPPING`) · 상품(`PRODUCT`) |
| 중요 공지 | `pinned` | 목록의 맨 위에 고정하는 공지 |
| 자주 묻는 질문 | `faq` | 질문 하나와 답. 번호(`faqId`) · 분류 · 질문 · 답의 문단. 시드에 적힌 순서가 많이 묻는 순서다 |
| 질문 분류 | `FaqCategory` | 주문 · 결제(`ORDER_PAYMENT`) · 배송(`SHIPPING`) · 취소 · 반품(`CANCEL_RETURN`) · 회원(`MEMBER`) · 제품 · 보증(`PRODUCT_WARRANTY`) |
| 순위의 종류 | `RankingKind` | 순위 화면이 보여 주는 순위. 인기상품(`POPULAR`) · 실시간랭킹(`REALTIME`). 뜻은 F002 §3 그대로다 |
| 현황 | `AdminSection.OVERVIEW` | 관리자의 첫 화면. 이미 있는 목록 조회에서 센 건수(`Tally`)를 모은다. `Tally`는 찾은 것 · 본 개수 · 다 세지 못했는지를 갖는다 |
| 이용약관 · 개인정보 안내 | `PolicyText` | 포트폴리오를 쓰는 안내. 법적 효력이 있는 약관이 아니다 |
| 고객센터 | `Route.Support` | 자주 묻는 질문 · 공지 · 문의 안내를 모은 화면. 문의를 받는 창구가 아니다 |

## 구조

`web`의 패키지 루트는 `com.gijun.commerce.client.web`이고 그 안은 다섯 패키지다 (ADR-0011). 한 패키지가 import해도 되는 `web` 패키지는 표의 셋째 열뿐이다.

| 위치 | 담는 것 | import해도 되는 `web` 패키지 |
|---|---|---|
| `Main.kt` | 진입점. 테마 · 라우터를 시작하고, 라우트를 화면에 잇는다 (로그인 · 관리자 확인, 없는 화면) | 전부 |
| `platform/` | 브라우저 어댑터: `BrowserStorage` · `BrowserClock` · `FetchTransport` · `ImageFiles`, 시각 포맷, `StateFlow` → Compose 상태 | 없음 |
| `app/` | `core` · `demo`의 공통 상태를 Compose 상태로 옮겨 화면에 내주는 얇은 껍데기: `Backend` · `Session` · `Theme` · `Router` · `ScrollRestore` · `CategoryMenu` · `CartBadge`. 화면은 `Backend.api`(`CommerceApi`) · `Backend.display`(`DisplayApi`) · `Backend.support`(`SupportApi`)만 부른다 | `platform` |
| `ui/` | 도메인을 모르는 부품. 디자인 시스템을 감싼 것이다: `Button` · `Card` · `PageHeader` · `StateBlock` · `Spinner` · `LoadView`(`ListLoadView` · `rememberLoad` · `rememberRetry`) · `SubmitState` · `Icon` · `AppLink` · `AmountRow` · `Field` · `FormField` · `FilterChips` · `DsGrid`(고른 행 `currentKey` · 정렬 끄기 `sortable` · 열 숨기기 `hiddenKeys`) · `DsObject` · `DsElements`(`confirm` · `toast`와 토스트의 동작 `ToastAction`) · `GridHtml`(`escapeHtml` · 표 안의 버튼 · 배지 · 표 안 버튼에 초점 주기 `focusGridActionSoon`) · `CursorListState`(커서로 잇는 목록의 상태: 불러오기 · 더 보기 · 바뀐 행 반영 · 처리 중인 행. 키 함수만 받는다) · `MoreButton` · `Narrow`(`rememberNarrow`, 768px 이하) · `Focus` · `Attempt` | `platform`, `app`의 `Router` |
| `shell/` | 셸: `Shell`(건너뛰기 링크 · 머리말 · 본문 · 꼬리말의 뼈대와 열림 상태) · `TopBar`(상단 바) · `SearchBox` · `CategoryBar` · `ShellFoot`(꼬리말의 고객 지원 · 약관 링크) | `platform`, `app`, `ui` |
| `feature/common/` | 두 영역 이상이 쓰는 도메인 부품: `Thumb` · `Price` · `ShippingFeeMark` · `ProductCard` · `QuantityStepper` · `Breadcrumb`(`Crumb` · `categoryCrumbs`) · `OrderLineRow` · `ShipmentStatusBadge` · `OrderStatusBadge` · `OrderCard` · `OrderWatch`(보이는 주문의 재고 확인 · 만료를 다시 읽고 남은 시간을 흐르게 한다) · `AreaHead`(영역의 제목 · 설명 · "더 보기") · `DisplayUnconnected` | `platform`, `app`, `ui` |
| `feature/<영역>/` | 화면. 아래 표 | `platform`, `app`, `ui`, `feature/common` |

| 영역 | 화면 (`<Name>Page`) | 조각 |
|---|---|---|
| `feature/display` | `MainPage` · `RankingsPage` · `RecommendationsPage` · `ExhibitionsPage` · `ExhibitionPage` | `DisplayArea` · `StripNotice` · `BannerCarousel` · `BannerSlide` · `DisplayLink` · `Shortcuts` · `ExhibitionTabs` · `ExhibitionRow` · `RankList` · `ProductShelf` · `RankedShelf`(순위 번호를 단 상품 카드) · `RankMark` · `SignInForRecommendations` · `PopularTicker`(셸의 분류 줄 오른쪽에 `Main.kt`가 꽂는다). 화면 밖의 상태는 `PopularRanking`(순위 띠가 부른 인기상품, 메인이 함께 읽는다) · `MainMemory`(고른 기획전 탭 · 배너) |
| `feature/catalog` | `ProductsPage` · `ProductPage` | `ProductListState`(목록과 "더 보기", 조건별로 남겨 두는 마지막 결과) · `SortSelect` · `SideMenu` · `CategoryChips` · `BuyBox` |
| `feature/cart` | `CartPage` | `CartLineRow` · `CartSummary` |
| `feature/checkout` | `CheckoutPage` | `CheckoutForm` · `AddressInput` · `CheckoutSummary` |
| `feature/order` | `OrdersPage` · `OrderDetailPage` | `OrderDetailState` · `OrderSide` · `StatusNoteCard` · `LateApprovalCard` · `ShortagesCard` · `PaymentDeadline` · `PayBox` · `ShipmentCard` · `PaymentsCard` · `Steps` |
| `feature/auth` | `LoginPage` · `SignupPage` | `CredentialForm`(두 화면이 같이 쓰는 폼) · `CredentialLinks` · `CredentialFields` · `CredentialState` · `SignedUpEmail` |
| `feature/member` | `MePage` | `RecentOrders` |
| `feature/support` | `SupportPage` · `NoticesPage` · `NoticePage` · `FaqPage` · `TermsPage` · `PrivacyPage` | `SupportCrumbs` · `SupportShortcuts` · `SupportContact` · `NoticeList` · `NoticeCategoryBadge` · `FaqList` · `FaqSearch` · `PolicyArticle`(약관 · 개인정보 안내의 본문) |
| `feature/admin` | `AdminPage` | `AdminLayout`(오른쪽 패널의 제목 · 안내 · 폼) · `PanelHint` · `PanelLoad`(패널이 기대는 보조 데이터의 불러오기 · 실패 · 다시 시도). 섹션은 `overview`(현황. 표와 폼 없이 `OverviewCard`와 세는 함수 `OverviewLoads`) · `category` · `product` · `inventory` · `shipment` · `promotion` · `exhibition`이고 저마다 `Admin<Name>Section`과 표의 행 · 열(`<Name>Grid`) · 폼(`<Name>Form`)을 둔다. `category`만 표 대신 나무 목록(`CategoryTreeList` · `CategoryRow`, 행의 동작을 묶은 `CategoryActions`)을 둔다. `display`는 이벤트 · 기획전 두 섹션이 같이 쓰는 표의 열(`DisplayStatusGrid`) · 확인 창(`ConfirmDisplayAction`) · 입력 칸(`Display<Name>Field`)이다 |

정적 자원은 `web/src/jsMain/resources`에 있다.

| 위치 | 담는 것 |
|---|---|
| `ds` · `fonts` | `@gijunpark/design-system` 0.3.0 생성물 (`ds/VERSION`). 직접 고치지 않는다 |
| `design` | 설계 그림 모음(`/design/`). `docs/diagrams/build.mjs`의 생성물이다. 직접 고치지 않고 `docs/diagrams/src`의 원본을 고쳐 다시 만든다 ([docs/diagrams/README.md](../docs/diagrams/README.md)) |
| `styles.css` | 화면 CSS와 앱 변수 `--cm-*` |
| `images/banners` | 메인 배너의 그림(`<이름>.webp`, 1280×448). `DemoDisplaySeed`의 기획전이 가리킨다 |
| `images/products` | 시드 상품의 그림(`<slug>.webp`, 256px). `catalog.json`의 `imageUrl`이 가리킨다. 파일이 없거나 읽지 못하면 화면이 자리 표시를 놓는다 |

## 디자인

- 구매자 화면의 구성은 지마켓을 참고했다: 상단 바의 검색창, 그 아래 분류 줄과 "전체 분류" 패널, 옆 메뉴로 좁히는 카드 목록, 상세의 구매 상자, 장바구니의 금액 요약, 장바구니 → 주문서 → 주문 상세(결제) → 주문 내역으로 이어지는 순서. 로고 · 브랜드 색 · 이미지 · 문구는 가져오지 않고 색 · 글꼴 · 부품은 디자인 시스템 것을 쓴다 (ADR-0011).
- 관리자 화면은 왼쪽이 목록, 오른쪽이 폼 패널이다. 목록의 버튼으로 행을 고르고, 되돌릴 수 없는 일은 확인 창을 거친다 ([M4-05](../docs/plan/M4/05-admin.md)). 목록은 표(`<ds-grid>`)이고, 위계가 있는 분류만 나무 목록이다 (ADR-0011).
  - **표**는 옆의 카드와 같은 표면이다. `styles.css`가 `<ds-grid>`의 컴포넌트 토큰을 다른 토큰으로 가리킨다: 반경 · 테두리 · 바탕은 카드 것(`--ds-card-*`), 행 · 머리줄 높이는 `--ds-density-control-lg`(compact에서 36px), 글자는 `--ds-font-size-label`, 머리줄은 띠 없이 `--ds-color-text-secondary`의 작은 글자, 칸 좌우 여백은 `--ds-space-12`. 세로선과 머리줄 글자 크기는 토큰이 없어 `.ds-grid-hcell` · `.ds-grid-cell` · `.ds-grid-check`를 덮어쓴다. 무엇을 덮었는지는 [디자인 시스템 피드백 기록](../docs/design-system-feedback.md)의 G-1에 있다.
  - **목록과 패널은 따로 산다.** `AdminLayout`이 바깥이고 목록의 불러오기(`ListLoadView`)는 왼쪽 자리 안에만 있다. 필터를 바꾸거나 목록이 실패해도 폼과 입력이 남는다. 목록은 `CursorListState`가 쥐고, 만들거나 바꾼 행만 고쳐 넣어 "더 보기"로 불러 둔 행이 남는다. 요청이 도는 행의 버튼은 꺼진다. 더 불러올 행이 남은 표는 정렬을 끈다(불러온 행만 정렬되기 때문이다). 폼이 가리키는 행은 표가 바탕색과 왼쪽 띠로 표시하고, 폼을 그만두면 초점이 그 행의 버튼으로 돌아간다 ([M4-18](../docs/plan/M4/18-admin-polish.md)).
  - **분류의 나무 목록**은 대분류마다 카드 하나이고 그 안에 중분류, 그 아래에 소분류를 세로선과 함께 들여 놓는다. 행은 이름 · 분류 ID(mono, 옅은 글자) · 행의 동작이다. 대분류 행은 아래 분류의 수를 적는다. 상태는 비활성일 때만 배지로 표시하고 비활성 분류에는 동작이 없다. 동작은 조용한(ghost) 버튼이다: "+ 중분류" · "+ 소분류", 이름 변경(연필), 비활성화(금지 표시). 아이콘 버튼은 `aria-label`에 분류 이름을 넣고 hover · 초점에서 툴팁(`.ds-tooltip`)으로 동작 이름을 보인다. 위험을 뜻하는 색은 비활성화 확인 창에만 있다. 폼이 가리키는 행(만들 분류의 상위 분류, 이름을 바꾸는 분류)은 바탕색으로 표시한다.
- 기본 테마는 light다. 시스템 설정을 따르지 않는다. 상단 바의 버튼으로 바꾸면 그 선택을 남긴다. `index.html`의 스크립트가 첫 그리기 전에 남긴 테마를 맞춘다.
- 밀도는 본문(`<main>`)의 `data-density`로 화면마다 건다. 구매자 화면은 `comfortable`, 관리자 화면은 `compact`다 (`shell/Shell`의 `DENSITY_BUYER` · `DENSITY_ADMIN`). 상단 바는 기본 밀도다.
- 셸은 상단 바(`--ds-shell-header-height`)와 분류 줄이고 둘이 화면 위에 붙는다. 붙는 높이는 앱 변수 `--cm-header-height`이고 `html`의 `scroll-padding-top`과 붙는 옆 메뉴 · 요약 상자의 `top`, 분류 패널 · 인기 패널의 `max-height`가 이 값을 쓴다.
  - **1024px 이하**: 메뉴를 접고 상단 바의 버튼으로 편다. 이메일은 숨기고 장바구니 바로가기를 보인다. 769~1024px에서는 상품 상세가 2단(그림 | 이름 · 구매 상자), 장바구니 · 주문서 · 주문 상세와 메인의 기획전 줄이 1단이다.
  - **768px 이하**: 검색창과 인기상품 순위 띠를 머리말 아래의 붙지 않는 줄(`.shell-sub`)로 내린다. 붙는 머리말은 상단 바 + 분류 줄 그대로다. 자리를 CSS가 아니라 `Shell`이 `matchMedia`로 옮기므로 DOM 순서와 보이는 순서가 같다.
  - **768px 이하 또는 `pointer: coarse`**: 구매자 화면과 머리말의 `--ds-density-control-sm` · `-md`를 `--cm-touch-target`(= `-lg`, 44px)으로 가리켜 버튼 · 입력 칸 · 칩의 높이를 맞춘다. 관리자 화면(`compact`)은 그대로다.
- **키보드**: 문서의 첫 초점은 "본문으로 건너뛰기" 링크다 (초점을 받을 때만 보인다). "전체 분류" 패널은 버튼 바로 다음에 있어 Tab으로 들어간다. 접은 메뉴는 펴면 첫 항목으로 초점이 간다. 둘 다 Esc(초점이 버튼으로 돌아온다) · 바깥 누르기 · 초점이 밖으로 나가기 · 안의 링크 누르기로 닫힌다.
- **인기상품 순위 띠**는 분류 줄의 오른쪽 끝에 있고 관리자 화면을 뺀 모든 화면에 나온다 (768px 이하에서는 머리말 아래의 붙지 않는 한 줄). 평소에는 "순위 + 상품 이름" 한 줄이 3초마다 다음 순위로 넘어가고, `prefers-reduced-motion`이면 1위에서 멈춘다. 마우스를 올리거나 버튼을 누르면(Enter · 탭) 1~10위의 그림 · 이름 · 가격이 아래로 열리고, Esc · 바깥을 누르기 · 초점이 나가면 닫힌다. 넘어가는 글자는 버튼의 이름(`aria-label`)에 넣지 않아 낭독기가 따라 읽지 않는다. 순위가 비었거나 불러오지 못하면 띠를 숨긴다. 순위는 처음 한 번과 메인 화면을 드나들 때만 다시 읽는다. 셸은 `feature`를 import하지 않으므로 `Shell`의 `barEnd` 자리에 `Main.kt`가 `PopularTicker`를 꽂는다.
- **메인의 기획전**은 제목 탭(`role="tablist"`, ← · → · Home · End)과 고른 기획전 하나다. 저절로 넘어가지 않는다. 기획전이 하나면 탭 없이 그 하나만 보인다. 768px 이하에서는 상품 줄이 옆으로 넘긴다.
- **화면 전환과 불러오기**
  - 조건(분류 · 검색어 · 정렬 · 상태)이 바뀌는 목록은 `ListLoadView`로 그린다. 새 결과가 올 때까지 앞 목록을 그대로 두고 `aria-busy`로 알리며, 그동안 앞 목록은 누를 수 없다(`inert`). 180ms가 넘으면 흐려진다. 내용은 그 목록을 부른 조건을 함께 받으니, 빈 목록의 문구와 "더 보기"는 지금 주소가 아니라 그 조건으로 쓴다. 실패하면 앞 목록을 버리고 오류를 보인다. 다른 상품 · 다른 공지처럼 대상이 바뀌는 화면은 `LoadView`를 쓴다.
  - 상품 목록은 조건(분류 · 검색어 · 정렬)마다 마지막 결과(쌓인 상품 · 커서)를 화면 밖에 여섯 개까지 남긴다(`ProductListState`). 돌아오면 남긴 목록을 바로 그리고 첫 쪽을 다시 받아, 앞이 같으면 그대로 두고 달라졌으면 새 첫 쪽으로 바꾼다(`ProductList.refreshed`). 메인의 기획전 탭과 배너 위치도 남는다(`MainMemory`). 새로 고치면 모두 사라진다.
  - 메인의 영역은 불러오는 동안 내용과 같은 높이의 자리(`DisplaySlot`, `--ds-color-bg-sunken`)를 둔다. 높이는 1440px · 390px에서 잰 값이고, 빈 영역은 내용이 오면 접힌다.
  - 스피너는 180ms가 넘을 때만 보인다(`ui/Spinner`). 불러오는 동안 본문은 화면 높이를 지켜 꼬리말이 올라오지 않는다.
  - 본문에 새로 들어온 내용만 `--ds-motion-duration-base`로 나타난다. 상단 바 · 꼬리말 · 스피너는 움직이지 않고, 주소의 쿼리만 바뀌면 본문을 다시 나타내지 않는다. `prefers-reduced-motion`이면 끈다.
  - 스크롤바 자리는 늘 비워 둔다(`scrollbar-gutter`). 화면이 바뀌면(경로가 바뀌면) 본문에 초점을 주되 스크롤은 움직이지 않는다. 주소의 쿼리만 바뀌면 초점을 옮기지 않는다 (정렬 · 필터를 키보드로 바꿔도 그 자리에 남는다).
  - 새 화면은 맨 위에서 시작하고, 뒤로 · 앞으로 가기와 새로 고침은 떠날 때의 스크롤로 돌아온다 (아래 "공통 부품 쓰는 법"의 `ScrollRestore`).
  - 분류 나무(`CategoryMenu`)는 처음 한 번과 로그인이 바뀔 때, 관리자가 분류를 고친 뒤에만 다시 읽는다. 읽지 못하면 분류 줄과 패널에 "다시 시도"를 놓는다.
- 강조색은 앱 변수 `--cm-accent*`이고 `styles.css` 맨 위에서 디자인 시스템의 brand 토큰(`--ds-color-brand-*`)을 가리킨다.
- 자주 묻는 질문의 펼침은 질문마다 제목(`h2`, 고객센터의 카드 안에서는 `h3`) 안의 버튼이다. 버튼이 `aria-expanded` · `aria-controls`를 갖고 답은 `role="region"`으로 그 버튼을 가리킨다. 여러 개를 함께 펼칠 수 있고 Enter · Space로 여닫는다.
- 상품 카드(`ProductCard`)의 이름은 제목 요소다. 수준은 놓이는 자리가 정한다: 목록 · 기획전 상세는 `h2`, 메인의 맞춤상품은 `h3`, 메인의 기획전은 `h4`. 메인의 이벤트 영역은 제목을 화면에 보이지 않고 낭독기에만 준다.
- 상품 이미지는 `Thumb`가 그린다. 주소가 없거나 읽지 못하면 같은 자리에 아이콘을 놓는다. 이미지는 장식이라 `alt`를 비운다 (이름이 바로 옆에 있다).

## 공통 부품 쓰는 법

화면이 같은 뼈대를 다시 쓰지 않도록 `ui` · `app`이 내주는 것이다. 인자는 모두 기본값이 있어 쓰지 않는 호출부는 그대로다.

| 부품 | 쓰는 법 |
|---|---|
| `Button(…, busy = true)` | 요청을 보내는 동안 켠다. `aria-busy` · `aria-disabled`를 달고 아이콘 자리에 스피너를 놓으며 누름(마우스 · Enter · Space, `submit` 포함)을 무시한다. native `disabled`가 아니라 초점이 버튼에 남는다. 폼의 제출 버튼은 `enabled = !busy` 대신 이것을 쓴다 |
| `Button(…, enabled = false)` | native `disabled`다. 다만 초점이 그 버튼에 있는 채로 꺼지면 초점을 잃지 않게 `aria-disabled`로 막고, 초점이 떠난 뒤 다시 그려질 때 `disabled`가 된다 |
| `LoadView(load, label, onRetry = …)` · `ListLoadView(…, onRetry = …)` | 실패 상자에 "다시 시도" 버튼을 놓는다. `val retry = rememberRetry()`를 두고 `rememberLoad(키, retry.turn) { … }`처럼 키에 `retry.turn`을 넣은 뒤 `onRetry = retry::again`을 넘긴다 |
| `rememberSubmitState()` (`SubmitState`) | 제출 폼의 뼈대다. `onSubmit`에서 `form.submit(firstInvalidId) { 요청 }`을 부른다. 틀린 칸이 있으면(`firstInvalidId`가 null이 아니면) 그 칸에 초점을 주고 끝내고, 없으면 `busy`를 켜고 요청을 보낸 뒤 실패를 `failure`(문구)에 담는다. 칸의 오류는 `form.submitted`일 때만 보이고, `FormError(form.failure)` · `Button(…, busy = form.busy, submit = true)`와 함께 쓴다. 성공해 폼을 비울 때 `form.reset()` |
| `ScrollRestore` (`app`) | `Router`가 떠날 때의 스크롤을 `history.state`에 남기고(스크롤이 멈추면 150ms 뒤, 이동 직전, `pagehide`), 뒤로 · 앞으로 가기와 새로 고침에서 되살린다. 문서가 그 높이에 닿을 때까지 3초 동안 프레임마다 맞추고 사용자가 움직이면(휠 · 터치 · 키 · 누르기) 그만둔다. 내용이 그보다 늦게 그려지는 화면("더 보기"로 이은 목록을 되살리는 화면)은 다 그린 뒤 `ScrollRestore.settle()`을 부른다. 남은 값이 있으면 그 자리로 옮기고 없으면 아무 일도 하지 않는다. 값만 읽으려면 `ScrollRestore.pending` |
| `CategoryMenu.load` (`app`) | 분류 나무의 불러오기 상태(`Load`)다. `tree`는 전과 같이 마지막으로 읽은 나무이고(읽기 전 · 실패하면 빈 목록), 한 번 읽은 뒤의 실패는 앞의 나무를 그대로 둔다. 다시 읽기는 `CategoryMenu.refresh()`. 나무가 빈 동안 분류 이름이 필요한 자리는 이름을 지어내지 않는다: 분류 화면의 제목 · 빵부스러기는 "분류의 상품"이고 옆 메뉴 · 메인의 바로가기는 불러오는 중 · 실패를 보인다 |
| `MoreButton(label, loading)` (`ui`) | 커서로 잇는 목록의 "더 보기"다. 도는 동안 `busy`라 초점이 버튼에 남는다 |
| `toast(message, tone, action = ToastAction(label) { … })` (`ui`) | 토스트에 동작 버튼 하나를 놓는다. 누르면 `onClick`을 부르고 토스트가 닫힌다. 동작이 있는 토스트는 10초 동안 떠 있고(초점이나 마우스가 올라가 있으면 멈춘다), `toast`가 돌려주는 함수로 먼저 닫는다. 화면을 떠나면 쓸 수 없는 동작은 떠날 때 닫는다 (`CartPage`의 "되돌리기") |
| `Button(…, describedBy = id)` (`ui`) | 버튼을 설명하는 요소(실패 문구 상자)를 `aria-describedby`로 잇는다 (주문서의 주문 버튼) |
| `actionButtonHtml(…, busy = true)` · `focusGridActionSoon(action, id)` (`ui`) | 표 안 버튼이다. 처리 중인 행의 버튼은 `aria-busy` · `aria-disabled`이고 누름을 무시한다. native `disabled`가 아니라 초점이 남는다. 표가 행을 다시 그려도 초점은 같은 행의 버튼으로 돌아가고, 그 행에 버튼이 없어지면 표(`<ds-grid>`)가 받는다 |
| `QuantityStepper(…, onInvalid = { … })` (`feature/common`) | 칸의 글자가 수량이 아닌 동안 `true`를 올린다. 칸은 초점을 잃으면 직전 수량으로 돌아가므로, 버튼을 마우스로 누를 때 막으려면 mousedown 때의 값을 쥐었다가 click에서 본다 (`BuyBox`) |

## 디자인 시스템 버전 올리기

```
npm pack @gijunpark/design-system@<버전> --registry https://git.gijun.net/api/packages/gijunpark/npm/
tar xzf gijunpark-design-system-<버전>.tgz
```

`package/dist/tokens.css` · `components.css` · `elements.js`를 `web/src/jsMain/resources/ds/`에, `package/dist/icons/`의 `LICENSE-lucide` · `icons.css` · `icons.json` · `sprite.svg`를 `ds/icons/`에, `package/fonts/pretendard/`의 내용을 `fonts/`에 덮어쓰고 `ds/VERSION`을 고친다.

## 규칙

### 화면 코드 (`web`)

- **의존 방향**은 "구조"의 표다. `feature`의 영역끼리, 관리자 섹션끼리는 서로 import하지 않는다. 두 영역이 같이 쓰게 된 도메인 부품은 `feature/common`으로 옮긴다. `./gradlew :web:checkStructure`(`allTests` · `check`에 물려 있다)가 import를 읽어 어긋난 곳을 알려 준다.
- **`ui`는 도메인을 모른다.** `Backend`를 부르지 않고 `core`의 `model` · `rule` · `nav` · `api`를 import하지 않는다. `core`에서 쓰는 것은 `state`(`Load`) · `format` · `text`뿐이다. 상품 · 주문 같은 것을 받아야 하는 부품은 `feature`에 둔다.
- **이름**: 라우트의 진입점은 `<Name>Page`, 관리자 화면의 탭 하나는 `Admin<Name>Section`, 폼은 `<Name>Form`, 표의 행 · 열을 만드는 곳은 `<Name>Grid`, 화면의 상태를 쥐는 클래스는 `<Name>State`(`remember<Name>State()`로 만든다)다. 카드 · 줄 같은 조각은 그리는 것의 이름을 쓴다 (`ProductCard` · `CartLineRow` · `PayBox`).
- **파일 하나에 공개 컴포저블 하나**이고 파일 이름이 그 이름이다. 그 컴포저블만 쓰는 작은 조각은 같은 파일에 `private`으로 둔다. `ui`에서 한 부품의 변형(`Button` · `IconButton`, `FormField` · `FormError`)은 한 파일에 둔다.
- **`<Name>Page` · `Admin<Name>Section`은 불러오기 · 상태 · 조립만 한다.** 긴 마크업과 폼은 조각으로 내린다. 다시 조회 · 시계 · 여러 동작이 얽힌 상태는 `<Name>State`로 뺀다 (`OrderDetailState`).
- **파일은 200줄 안팎까지다.** 넘으면 조각을 내린다. 쪼개면 한 흐름이 여러 파일로 흩어져 읽기 어려워지는 경우에만 넘긴다.
- **순수 계산 · 판정은 `core`의 `rule` · `format`에 두고 테스트를 단다** (`MainDisplay` · `EmailRules`가 그렇게 내려온 것이다). `web`에는 Compose · DOM · 브라우저가 있어야 하는 코드만 남긴다. CSS 클래스 · 아이콘 이름을 고르는 일은 `web`의 것이다.

### 공통

- 화면 CSS(`styles.css`)는 `--ds-*` 토큰만 쓴다. 숫자 색 · hex를 직접 쓰지 않는다. 앱 변수는 `--cm-*`이고 기존 토큰을 가리키기만 한다.
- 서버 계약 값(경로 · 에러코드 · enum 이름)은 `contract`에만 적는다. 화면 코드에 문자열로 쓰지 않는다. 바뀌면 F001을 먼저 고친다. F001에 없는 값은 넣지 않는다.
- 화면 문구는 전부 `core`의 `text`에 둔다. 오류 · 안내뿐 아니라 버튼 · 제목 · 라벨 · placeholder · `aria-label` · 빈 상태 · 토스트까지이고, `web`의 Kotlin 소스에 한글 리터럴을 쓰지 않는다. 숫자 · 이름을 끼우는 문구는 함수로 둔다. 셸은 `ShellText`, 화면 제목 · 메뉴 이름은 `NavText`, 영역의 문구는 그 영역의 파일이다. **뜻이 같은 낱말은 한 곳에만 둔다.** 영역을 가리지 않는 낱말(더 보기 · 전체 · 돌아가기)은 `UiText`에, 도메인의 낱말은 그 도메인의 파일에 두고(로그인은 `AuthText`, 금액 줄은 `SalesText`, 배송지 칸은 `CheckoutText`, 송장 번호는 `ShipmentText`, 상품 · 분류는 `ShopText`) 다른 영역이 그것을 쓴다. 글자가 같아도 뜻이 다르면(상태의 "공개"와 버튼의 "공개", 목록과 한 건의 "불러오는 중") 따로 둔다. `core`의 `text` 밖(`nav` · `format` · `rule`)에는 화면에 나가는 한글을 두지 않는다. 문구에 들어가는 판매 규칙의 숫자(20가지 · 2MiB)는 `CommerceRules`에서 끼워 넣는다. 저장 키는 `StorageKeys`에 둔다. `index.html`의 테마 스크립트만 `commerce-theme`을 직접 쓴다.
- 금액 · 수량은 `Long`이다. 곱셈 · 덧셈은 `ExactMath`로 한다. `<ds-grid>`에는 포맷한 글자나 숫자로 바꿔 넘긴다.
- `<ds-grid>`의 `render`는 HTML을 돌려준다. 사용자 입력에서 온 글자는 `escapeHtml`을 거친다.
- **테스트는 Kotest `FunSpec`** 이고 `jvmTest` · `jsNodeTest` 둘 다로 돈다. 이름은 `test("~면 ~다")` 꼴의 한국어 문장이고, 단언은 kotest 단언(`shouldBe` · `shouldThrow` · `withClue`)을 쓴다. 테스트마다 새 상태가 필요한 스펙(`DemoFixture`를 쥔 스펙)은 `isolationMode = IsolationMode.InstancePerRoot`를 둔다. JS에서는 애너테이션 설정(`@DisplayName` 등)이 먹지 않아 스펙 이름은 클래스 이름 그대로이고, mockk는 JVM 전용이라 가짜 구현은 손으로 쓴다. 테스트 이름에 `.`을 넣지 않는다 (JS 리포트가 공백으로 바꾼다). JS 리포트의 `Kotest.Executor` 한 건은 Kotest의 진입점이다.
- 테스트 출력(테스트별 결과, 실패의 원인 · 스택 · 표준 출력, 태스크별 요약)은 `client/build.gradle.kts`가 정한다.
- 소스(`*.kt` · `*.kts`)에 주석을 쓰지 않는다.
