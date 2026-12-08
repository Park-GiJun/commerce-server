# M4-08. 메인 화면: 전시의 다섯 영역을 더미로

> 근거: [F002 §2 · §3 · §5 · §6 · §8 · §9](../../design/F002-display-main.md) · [ADR-0012](../../adr/0012-display-service.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [M4 "화면 기준"](../M4-console.md). 선행: M4-04 · M4-09.
> 끝나면: 콘솔의 첫 화면이 전체 상품 목록이 아니라 전시다. 이벤트 띠 · 배너, 기획전, 인기상품, 실시간랭킹, 맞춤상품이 더미 백엔드 위에서 F002의 규칙대로 보이고, 관리자가 이벤트와 기획전을 만들어 공개 · 종료한다. 백엔드(`display-service`)는 [M5](../M5-display.md)다.

## 단계

- [x] 1. 문서: 구매 이력을 다시 만드는 범위를 `order.paid`의 보존으로 푼다 (F002 §7 · §8.4, ADR-0012, M5 계획의 할 일). M4 계획의 단계 표 · 화면 기준 (Claude, 문서 커밋을 따로 둔다)
- [x] 2. `contract`: 전시의 경로(`DisplayApiPaths` · `AdminDisplayApiPaths`), enum(`PromotionPlacement` · `DisplayStatus` · `RecommendationBasis` · `BucketGranularity`), 규칙 값(`DisplayRules`), 에러코드 (Claude)
- [x] 3. `core`: 전시 포트 `DisplayApi`, 화면 모델, 순수 함수(노출 판정 · 노출 순서, 버킷 자리 · 창 · 정리, 순위의 동률, 맞춤상품), 관리자 폼 규칙, 문구, 라우트(`/` · `/products` · `/exhibitions/{exhibitionId}` · `/admin/promotions` · `/admin/exhibitions`) (Claude)
- [x] 4. `demo`: 행사 · 기획전의 상태 전이와 공개 조회, 결제 승인에서 판매 버킷 · 구매 이력, 순위 둘, 맞춤상품, 버킷 정리, 전시 시드, 저장본 `version` 4 (Claude)
- [x] 5. `web`: 메인 화면, 기획전 상세, 전체 상품 목록의 주소 이동, 관리자의 이벤트 · 기획전 화면, 자리 배너 (Claude)
- [x] 6. 상품 그림 91장 (`client/web/src/jsMain/resources/images/products/<slug>.webp`, M4-09의 단계 6) (Claude)
- [x] 7. `client/README.md`, 확인과 스크린샷 (Claude)

## 확인 기준

- `client/`에서 `./gradlew clean allTests :web:jsBrowserDistribution`이 통과한다.
- 개발 서버(`http://localhost:19630`) + 헤드리스 Chrome으로 메인 화면이 로그인 전 · 후에 돌고, 주문을 결제한 뒤 순위와 맞춤상품이 바뀌고, 관리자가 만든 이벤트 · 기획전이 메인에 나온다. 데스크톱(1440px) · 390px · 키보드, 콘솔 오류.

## 규칙과 테스트

| 규칙 (F002) | 순수 함수 · 자리 | 테스트 |
|---|---|---|
| 노출은 `PUBLISHED`이고 `startsAt <= now < endsAt`일 때다. 기간은 상태를 바꾸지 않는다 (§2 · §9-1) | `core` `DisplayVisibility.isVisible`, `demo` `visiblePromotions` · `visibleExhibitions` | `core` `DisplayTest`, `demo` `DisplayTest` |
| 상태는 `DRAFT → PUBLISHED → ENDED`, `DRAFT → ENDED`. 공개는 초안만(409), 끝 시각이 지났으면 422, 종료는 멱등 (§2 · §6) | `core` `canPublish` · `canEnd` · `isPeriodEnded`, `demo` `publishPromotion` · `endPromotion` · `publishExhibition` · `endExhibition` | 같은 둘 |
| 노출 순서는 `displayOrder` 오름차순 → 시작 시각 내림차순 → ID. 띠 1 · 배너 5 · 기획전 5 · 앞 상품 4 (§2 · §6) | `core` `DisplayVisibility.ordered`, `contract` `DisplayRules` | 같은 둘 |
| 제목 1~60자, 설명 0~500자, 순서 0~999, 기간 `startsAt < endsAt`, 배너는 이미지가 필수, 기획전 상품 1~20개 · 겹치지 않음 (§2 · §3) | `contract` `DisplayRules`, `core` `PromotionForm` · `ExhibitionForm` | `core` `DisplayTest`, `demo` `DisplayTest` |
| 기획전에는 사본에 있는(=공개된) 상품만 넣는다. 아니면 `PRODUCT_NOT_DISPLAYABLE` (§6) | `demo` `createExhibition` | `demo` `DisplayTest` |
| 관리자 API는 `ADMIN`만(403), 로그인 없으면 401. 목록은 생성 내림차순 · `status` · `size` · `cursor` (§6) | `demo` `adminPromotionPage` · `adminExhibitionPage` | `demo` `DisplayTest` |
| 판매는 결제 승인된 주문에서만 센다. 한 건이 분 · 시 버킷 둘에 들어가고 자리는 결제 시각을 내림한 값이다 (§5.2 · §9-2) | `core` `SalesWindow.bucketsOf`, `demo` `recordPaidOrder` · `addSale` | `core` `DisplayTest`, `demo` `SalesRankingTest` |
| 실시간랭킹은 분 버킷 60개, 인기상품은 시 버킷 168개의 합이다. 버킷은 2시간 · 8일 뒤 지운다 (§5.3 · §5.4) | `core` `SalesWindow.windowOf` · `sweepCutoff`, `demo` `ranking` · `sweepBuckets` | 같은 둘 |
| 동률은 수량 → 가장 최근 버킷 → `productId` (§5.3) | `core` `SalesRanking.rank` | 같은 둘 |
| 맞춤상품: 최근 산 분류 5개의 인기상품에서 산 것을 빼고, 모자라면 전체 인기상품으로 채운다. 이력이나 분류가 없으면 전체 인기상품(`POPULAR`). 로그인이 없으면 401 (§5.5) | `core` `Recommendation.memberCategories` · `recommend`, `demo` `recommendations` | 같은 둘 |
| 시드에서 다섯 영역이 처음부터 찬다 | `demo` `DemoDisplaySeed` | `demo` `SalesRankingTest.shopSeedShowsEveryAreaFromTheStart` |
| gateway 모드의 전시 포트는 M4-06의 다른 기능과 같은 코드 · 문구(`GATEWAY_NOT_CONNECTED`, `GatewayText.NOT_CONNECTED`)로 거절한다 | `core` `UnconnectedDisplayApi` | `core` `DisplayTest` |
| `/`는 메인, 전체 상품은 `/products`, 기획전 상세는 `/exhibitions/{exhibitionId}`, 관리자는 `/admin/promotions` · `/admin/exhibitions`(`?status=`) | `core` `Route` · `AdminDisplayParams` | `core` `DisplayTest` · `RouteTest` |

## 기록

- **확인한 것** (2026-12-08, JDK 25, Windows):
  - `clean allTests`: 317건 통과 (`contract` 12 · `core` 64 · `demo` 82, 각각 jvm과 js. `demo`의 jvm은 `SeedCatalogFileTest`가 하나 더 있다).
  - `:web:jsBrowserDistribution`: 통과. `commerce-console.js` 약 1.41MiB (09는 1.23MiB).
  - 개발 서버 + 헤드리스 Chrome(CDP) 시나리오 33건 통과. 본 것: 제목, 띠, 배너 3장과 자리 그림, 기획전 3건과 앞 상품 4개씩, 실시간랭킹, 인기상품 10개, 로그인 전의 로그인 안내, 분류 바로가기, Tab만으로 배너 넘김 버튼에 닿아 Enter로 넘기는 것과 포커스 표시, 배너 → 기획전 상세, 없는 기획전의 안내, `/products`의 전체 상품, 로그인 뒤 맞춤상품(전체 인기상품 기준), 상품 12개를 담아 주문 · 결제한 뒤 실시간랭킹 1위 · 인기상품 7위에 오르고 맞춤상품이 산 분류 기준으로 바뀌며 산 상품이 빠지는 것, 관리자 빈 폼의 오류, 이벤트(배너) 만들기 → 공개 → 메인 배너에 나옴 → 종료 → 사라짐, 기획전 만들기(상품 5개 고르기 · 순서 바꾸기) → 공개 → 상품 보기 → 메인에 나옴, 상태 필터, 390px에서 가로 넘침 없음(메인 · 기획전 상세 · 관리자 둘).
  - 화면 (light): [메인](08-main-display/main-desktop.png) · [배너를 키보드로 넘김](08-main-display/main-banner-keyboard-desktop.png) · [로그인 뒤](08-main-display/main-signed-in-desktop.png) · [주문 뒤](08-main-display/main-after-order-desktop.png) · [관리자가 만든 것이 나온 메인](08-main-display/main-admin-created-desktop.png) · [기획전 상세](08-main-display/exhibition-desktop.png) · [관리자 이벤트](08-main-display/admin-promotions-desktop.png) · [공개한 뒤](08-main-display/admin-promotions-published-desktop.png) · [기획전 폼](08-main-display/admin-exhibitions-form-desktop.png) · [관리자 기획전](08-main-display/admin-exhibitions-desktop.png)
  - master(M4-06 gateway 모드) 위로 rebase한 뒤 `clean allTests :web:jsBrowserDistribution`과 더미 시나리오 33건을 다시 돌려 통과했다. `?backend=gateway`(백엔드 없음)의 첫 화면: 안내와 "전체 상품" 버튼 · 바로가기가 나오고, 오류 표시와 전시 호출이 없고, 버튼이 `/products`로 가고, 기획전 상세도 안내이고, 390px에서 넘치지 않고, `?backend=demo`로 돌아오면 전시가 다시 나온다. [gateway 모드의 첫 화면](08-main-display/main-gateway-desktop.png)
  - 화면 (390px): [메인](08-main-display/main-mobile.png) · [기획전 상세](08-main-display/exhibition-mobile.png) · [관리자 기획전](08-main-display/admin-exhibitions-mobile.png)
  - 상품 그림 91장을 넣은 뒤(단계 6) `clean allTests :web:jsBrowserDistribution`과 더미 시나리오 33건을 다시 돌려 통과했다. 배포 산출물의 `images/products`에 91장이 들어가고, 시나리오의 콘솔 오류 · 예외가 0건이다(그림 404 0건). 전체 상품 목록 · 검색 · 관리자 상품 표에서 깨진 그림이 없다. 화면 13장(gateway 모드의 첫 화면을 뺀 전부)을 그림이 들어간 것으로 다시 찍었다. 긴 화면은 `loading="lazy"` 그림이 불리도록 끝까지 훑은 뒤 찍었다.
- **확인하지 못한 것**:
  - 영역 하나가 실패했을 때의 화면(오류 문구 · "다시 불러오기")은 더미가 실패하지 않아 브라우저에서 보지 못했다.
  - gateway 모드의 관리자 이벤트 · 기획전 안내는 gateway 모드에 로그인이 없어 브라우저에서 보지 못했다. 메인 · 기획전 상세와 같은 부품이다.
  - 화면 낭독기, dark 테마.
- **전시 시드는 `infra/seed/catalog.json`에 넣지 않고 `demo`의 `DemoDisplaySeed.kt`에 둔다.** 기간이 시드를 만든 시각에 상대적이고, 과거 판매는 백엔드에 넣을 길이 없고(`order.paid`로만 생긴다), 전시의 관리자 API는 M5까지 없다. `catalog.json` · `seed.sh`는 분류 · 상품의 것이다. M5에서 `infra/seed/display.json`으로 올릴 수 있다.
- **시드**: 기획전 다섯(공개 셋 · 사흘 뒤 시작하는 예약 공개 하나 · 초안 하나), 배너 셋(공개한 기획전으로 이어진다), 띠 둘(하나는 종료), 상품 24개의 지난 7일 판매. 과거 판매는 주문 없이 버킷에 바로 넣었고 재고를 줄이지 않는다. 시드를 만든 지 1시간이 지나면 실시간랭킹이, 7일이 지나면 인기상품이 비어 그 영역이 숨는다 (F002 §5: 빈 영역은 숨긴다).
- **버킷 정리는 더미에서 호출마다 한다.** 타이머가 없다 (M4-02의 방식).
- **공개 요청은 상태(409)를 기간(422)보다 먼저 본다.** F002 §6에 순서가 없어 정한 것이다.
- **응답 본문의 모양은 콘솔의 가정이다.** 공개 · 종료가 바뀐 행을 돌려주고, 관리자 기획전 목록의 행이 `productCount`를 싣는다고 보았다. F002 §6은 경로와 요지만 정한다.
- **실시간랭킹은 화면을 열 때 한 번 부른다.** 주기적으로 다시 부르는 것은 F002에 없어 넣지 않았다.
- **배너는 저절로 넘어가지 않는다.** 앞 · 뒤 버튼과 "1 / 3" 표시만 있다. 움직임이 없어 `prefers-reduced-motion`으로 끌 것이 없다.
- **배너 그림은 자리 그림이다.** `images/banners/{pc-build-starter,keyboard-week,home-office}.svg`는 선으로 그린 임시 그림이고 제목은 HTML이 얹는다. 그림이 없거나 깨지면 토큰 색의 바탕만 보인다.
- **gateway 모드([M4-06](06-gateway.md))에서 전시는 안내로 나온다.** 메인 · 기획전 상세 · 관리자의 이벤트 · 기획전은 전시 API를 부르지 않고 "전시는 아직 gateway에 연결되지 않았습니다" 안내를 놓는다(오류 표시가 아니다). 메인의 안내에는 "전체 상품" 버튼이 있고 그 아래 분류 바로가기 줄이 그대로 나와, 첫 화면에서 상품 목록으로 가는 길이 보인다. `Backend.display`는 더미가 아니면 `UnconnectedDisplayApi`이고, 화면이 부르더라도 M4-06의 다른 기능과 같은 문구로 거절한다. HTTP 구현은 M5다.
- **저장본 `version`을 4로 올렸다.** 옛 저장본은 버리고 새 시드에서 시작한다.
- **배너의 자리 그림은 [M4-10](10-product-image-upload.md)에서 그린 그림(`<name>.webp`)으로 바뀌었다.** 자리 SVG 셋은 지웠고 저장본 `version`은 5다. 아래 화면은 그 뒤에 다시 찍은 것이다(gateway 모드 화면은 그대로).
- **상품 그림**(단계 6)은 FLUX.2-klein-9B(비상업 라이선스)로 만든 생성 그림이다. 512px PNG를 256px webp(품질 80)로 줄여 넣었고 91장이 합쳐 약 210KiB다. 원본 PNG와 프롬프트는 저장소에 두지 않는다. 그림이 없는 상품 하나(`dust-filter`)는 자리 표시가 나온다.
