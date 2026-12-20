# M4-16. 구매자가 상품을 찾는 화면 다듬기: 메인 · 상품 목록 · 상세 · 고객 지원

> 근거: [M4 "화면 기준"](../M4-console.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [client/README.md](../../../client/README.md) "화면 코드" · "디자인". 선행: M4-08 · M4-13 · M4-14.
> 끝나면: 상세에서 돌아와도 늘려 둔 목록과 고른 탭 · 배너가 그대로이고, 메인은 불러오는 동안 자리가 밀리지 않고, 없는 상품 · 빈 검색 결과에 나갈 길이 있다. 새 기능은 없다.

## 단계

- [x] 1. 목록 상태 유지: 조건(`ProductQuery`)마다 마지막 결과를 화면 밖에 남긴다 (`ProductListState`, `core`의 `ProductList`) (Claude)
- [x] 2. 메인의 자리 밀림: `DisplayArea`가 영역별 자리(`DisplaySlot`)를 둔다 (Claude)
- [x] 3. 상품 상세의 출구: `PRODUCT_NOT_FOUND`면 안내와 "전체 상품" 버튼 (Claude)
- [ ] 4. 구매 상자: (b) 성공 문구 한 번, (c) 문구를 `core`로는 했다. (a) 무효 수량은 하지 않았다 (아래 "하지 않은 것")
- [x] 5. 검색 · 빈 결과: 검색어는 칩 하나로, 빈 결과에 버튼, 끝 문구는 "더 보기"를 누른 목록에만 (Claude)
- [x] 6. 상세의 정보 위계: 이름 → 가격 · 배송비 → 설명 → 상품 번호 (Claude)
- [x] 7. 겹친 조각: `ProductCard` · `ShippingFeeMark` · `Breadcrumb`을 `feature/common` 하나로, 분류 칩은 `ui/FilterChips` (Claude)
- [x] 8. 메인의 제목 위계 (Claude)
- [x] 9. 기획전 탭 · 배너 위치 유지 (`MainMemory`) (Claude)
- [x] 10. 인기상품을 한 곳에서 부른다 (`PopularRanking`) (Claude)
- [x] 11 · 12. 안내 · 오류 문구를 `core`의 `ShopText` · `DisplayText`로 (Claude)

## 확인 기준

- `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과한다 (`ProductListTest`).
- 전체 상품에서 "더 보기"를 두 번 누르고 상품에 들어갔다가 뒤로 오면 60개가 바로 보인다.
- 메인에서 고른 기획전 탭과 배너가 상세에 다녀와도 그대로다.
- `/products/P9999`에 "전체 상품" 버튼이, 결과가 없는 검색에 "검색어 지우기" 버튼이 있다.

## 기록

- **범위** (2026-12-20, 사용자 요청 "frontend 개선 추가 진행"). 콘솔을 훑어 뽑은 개선 항목을 네 묶음(공통 · 구매자 탐색 · 구매 흐름 · 관리자)으로 나눈 것 가운데 둘째다. 고친 곳은 `feature/display` · `feature/catalog` · `feature/support`, `feature/common`의 `Breadcrumb` · `ProductCard` · `ShippingFeeMark`, `core`의 `ShopText` · `DisplayText` · `rule/ProductList`, `styles.css`의 메인 · 목록 · 상세 규칙이다. `ui` · `shell` · `app` · `Main.kt`, 장바구니 · 주문 · 관리자 영역, `@media`의 배치 규칙은 다른 묶음이 고친다.
- **목록은 남긴 것을 바로 그리고 첫 쪽을 다시 받는다.** 남긴 목록만 믿으면 관리자가 방금 공개한 상품이 조건을 바꿀 때까지 보이지 않는다. 그래서 돌아오면 남긴 목록을 그리면서 첫 쪽을 다시 받고, 남긴 목록의 앞이 새 첫 쪽과 같으면(상품 값까지) 그대로 두고, 달라졌거나 새 첫 쪽이 목록의 전부면 새 것으로 바꾼다(`ProductList.refreshed`). 둘째 쪽부터의 변화는 잡지 못한다. 다시 받기가 실패하면 `ListLoadView`의 규칙대로 남긴 목록을 버리고 오류를 보인다. 남기는 수는 조건 여섯 개이고 메모리에만 있어 새로 고치면 사라진다.
- **"더 보기"가 도는 중에 목록이 바뀌면 받은 쪽을 버린다.** 받은 쪽은 누를 때의 커서가 지금 목록의 커서와 같을 때만 붙인다.
- **끝 문구**는 상태를 따로 두지 않고 "한 쪽(20개)보다 많이 보고 있는가"로 정한다(`ProductList.sawMore`).
- **검색어는 칩으로 남겼다.** 부제의 "“검색어” 검색 결과"를 뺐다. 칩에는 지우는 동작이 있고 부제에는 없기 때문이다. 검색 중에는 부제가 비고, 가게 소개 문구는 검색어가 없는 전체 상품에만 나온다.
- **빈 검색 결과의 예시를 고쳤다.** 안내가 "키보드"처럼 줄여 보라고 했는데, 검색은 상품 이름만 보고 시드의 상품 이름 144개에 "키보드"가 없어 그 예시로도 결과가 없었다. 실제로 걸리는 "Kadenz"(16개)로 바꿨다. 분류 이름까지 찾는 것은 F001 §11의 전문 검색이라 하지 않는다.
- **상세의 가격은 이름 아래로 올렸다.** 가운데 카드는 이름 → 큰 가격과 배송비(상품 한 개 기준) → 설명 → 상품 번호 순이다. 구매 상자는 큰 가격 대신 "가격" 줄로 시작하고 가격 → 수량 → 배송비(수량을 곱한 금액 기준) → 상품 금액 순이다. `.product-detail`의 열 정의는 그대로이고 `.product-summary`만 더했다.
- **담기의 성공 문구는 구매 상자의 `role="status"` 문단 하나다.** 토스트를 뺐다. 문단은 버튼 옆에 남아 있고 낭독기가 한 번만 읽는다. 오류는 다른 화면처럼 토스트다.
- **자리의 높이는 잰 값이다.** 1440px · 390px에서 내용의 높이를 재서 토큰의 배수로 적었다: 이벤트(띠 + 배너) 346px, 기획전 472px(768px 이하 560px), 실시간랭킹 336px(944px), 맞춤상품 800px(1632px). 상품 줄은 카드가 너비를 따라 커져 중간 너비에서는 어긋난다(1024px의 기획전은 392px라 80px 줄어든다). 빈 영역은 내용이 오면 접힌다. 처음 180ms 동안 자리를 감추는 규칙(`.display-area-state:has(.spinner.is-waiting)`)은 그대로라 빠른 응답에서는 자리 그림이 보이지 않고 높이만 지킨다. 실패의 상자는 작은 그대로다.
- **인기상품은 순위 띠가 부르고 메인이 읽는다.** `PopularRanking`이 마지막 결과를 쥐고, `PopularTicker`가 화면이 바뀔 때 다시 부른다. 메인은 "아무것도 없는 가게"의 판정에만 그 값을 읽는다. 띠가 없으면 값이 `Loading`에 머물러 빈 가게 안내가 나오지 않는다. 지금은 `Main.kt`가 관리자 화면 밖의 모든 화면에 띠를 꽂는다.
- **빵부스러기는 `Breadcrumb(crumbs)` 하나다.** 주소가 없는 칸이 지금 위치(`aria-current`)다. 분류 경로는 `categoryCrumbs`가 만들고, 고객 지원은 `SupportCrumbs`가 칸만 만들어 넘긴다.
- **하지 않은 것**
  - 4 (a) 수량 칸이 무효일 때 담기를 막는 일. 무효 여부는 `QuantityStepper` 안의 글자에만 있다. 구매 상자에서 DOM의 칸을 읽는 방법도 따져 봤지만, 칸에서 초점이 나가는 순간(`change`) 칸이 직전 유효 수량으로 되돌아가고 그 뒤에 버튼의 `click`이 오므로 누른 시점에는 이미 유효한 값이다. `QuantityStepper`가 무효 여부를 올려 보내야 한다(구매 흐름 묶음).
  - 상세의 "다시 시도", 담기 · "더 보기" 버튼의 진행 표시. 아래 "공통 묶음이 머지된 뒤 이을 자리".
  - 찜 · 리뷰 · 인기순 정렬 · 전문 검색 · 순위의 오르내림 (M4에서 하지 않는 것).
- **공통 묶음이 머지된 뒤 이을 자리**
  - `catalog/ProductPage.kt`의 `LoadView(product, …)`: `onRetry`. 지금 `rememberLoad(productId)`에는 다시 부르는 키가 없어 키도 함께 둔다.
  - `catalog/BuyBox.kt`의 "장바구니 담기" `Button`: `busy = busy`.
  - `catalog/ProductsPage.kt`의 "더 보기" `Button`: `busy = state.loadingMore`.
  - `Router`의 스크롤 복원: 남긴 목록은 돌아온 첫 그리기에 이미 전체 높이로 있다. 복원이 그 뒤에 돌면 맞는다. 이 브랜치에는 복원이 없어 함께 보지 못했다.
  - `CategoryMenu`의 불러오기 상태: `ProductsPage`의 옆 메뉴 · 빵부스러기와 메인의 `Shortcuts`가 분류 나무가 빈 동안 비어 있다.
  - 769~1024px의 상세 2단: `.product-head` 안에 `.product-summary`(가격 · 배송비)가 생겼다.
  - 구매 흐름 묶음이 `QuantityStepper`에 무효 콜백을 더하면 `BuyBox`가 그것으로 담기를 막는다.
- **검증** (2026-12-20): `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과했다(JDK 25). 새 테스트는 `ProductListTest` 6건이고 jvm · js 둘 다로 돈다. 돌리지 않은 것: `:contract` · `:demo`의 테스트(바꾸지 않았다), 루트 빌드와 서버 테스트.
- **화면을 봤다** (2026-12-20): 산출물을 정적 서버로 띄워 헤드리스 Chrome(CDP)으로 열었다. 콘솔 오류 · 예외는 0이다.
  - 전체 상품에서 "더 보기" 두 번(60개, 초점은 새로 온 첫 카드) → 46번째 카드로 상세 → 뒤로: 50ms 뒤에 이미 60개다. 끝까지 누르면 143개와 "상품 143개를 모두 봤습니다"가 나오고, 첫 쪽만 본 목록(검색 결과 16개)에는 끝 문구가 없다.
  - 메인에서 셋째 탭과 셋째 배너를 고르고 상품에 다녀오면 그대로다.
  - `/products?q=Kadenz`는 부제 없이 칩 하나와 16개, `/products?q=zzzz&sort=PRICE_ASC`의 "검색어 지우기"는 `/products?sort=PRICE_ASC`로 간다.
  - `/products/P9999`는 "지금은 볼 수 없는 상품입니다"와 "전체 상품" 버튼이다.
  - 담으면 문단에 문구가 한 번 나오고 토스트는 없다.
  - 메인의 제목은 `h1`(숨김) → `h2` 이벤트(숨김) · 기획전 · 실시간랭킹 · 맞춤상품 → `h3` 기획전 제목 → `h4` 상품 이름이고, 목록의 상품 이름은 `h2`다.
  - 390px에서 메인 · 분류 목록 · 상세에 가로 넘침이 없고(`scrollWidth` = 390) 분류 칩 줄이 보인다. 공지사항 · 공지 상세의 빵부스러기가 전과 같은 마크업이다.
  - 자리의 높이는 영역에 자리 요소를 넣어 쟀다(위의 값). 더미는 바로 답해 불러오는 모습을 그대로 볼 수 없어서다.
  - 보지 못한 것: 실제 gateway를 띄운 `mixed`(자리가 실제로 보이는 경우), 화면 읽기 프로그램으로 듣기, 768~1024px의 중간 너비, 장바구니 · 주문 · 관리자 화면의 회귀(고치지 않았다).
- **화면**: [상세](16-buyer-browse-polish/product-1440.png) · [390px](16-buyer-browse-polish/product-390.png) · [없는 상품](16-buyer-browse-polish/product-gone-1440.png), [검색](16-buyer-browse-polish/search-1440.png) · [빈 검색 결과](16-buyer-browse-polish/search-empty-1440.png), [메인의 자리(기획전 자리를 넣어 찍은 것)](16-buyer-browse-polish/main-slot-1440.png).
