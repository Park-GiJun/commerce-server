# M4-03. 구매자 화면: 분류 · 상품 목록 · 상세 · 장바구니

> 근거: [F001 §2 · §5.2 · §5.4 · §6](../../design/F001-core-commerce-loop.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [M4 "화면 기준"](../M4-console.md). 선행: M4-02.
> 끝나면: 회원이 분류 · 검색 · 정렬로 상품을 찾아 상세에서 장바구니에 담고, 장바구니에서 수량을 바꾸고 뺀다. 더미 백엔드 위에서 돈다.

## 단계

- [x] 1. 문서: ADR-0011에서 거래소 참고를 지우고 구매자(지마켓 구성 + 디자인 시스템) · 관리자(표 중심) · 테마 · 밀도를 적는다. F001에 상품 이미지 · 검색 · 정렬 · 페이지를 더한다. M4 · M1 계획을 맞춘다 (Claude)
- [x] 2. `contract`: 쿼리 이름 `q` · `sort` · `size`, `ProductSort`, 검색어 길이 · 페이지 크기 · 이미지 주소 규칙 (Claude)
- [x] 3. `core`: 모델의 `imageUrl`, `ProductQuery` · `ProductPage`, 분류 라우트, `CategoryTree`, `ListParams`, 담기 수량 · 무료 배송까지, 문구(`SalesText` · `ProductSortText`), 기본 테마 light + 테스트 (Claude)
- [x] 4. `demo`: 검색 · 정렬 · 커서 페이지의 순수 로직, 이미지 주소의 사본(장바구니 줄 · 주문 줄), 시드 이미지, 저장본 `version` 2 + 테스트 (Claude)
- [x] 5. `web`: 셸(검색창 · 분류 줄 · "전체 분류" 패널 · 장바구니 배지), 상품 목록(카드 · 옆 메뉴 · 칩 · 정렬 · 더 보기), 상세(구매 상자), 장바구니(수량 · 빼기 · 금액 요약), 썸네일과 빈 자리 (Claude)
- [x] 6. `client/README.md`, 확인과 스크린샷 (Claude)

## 확인 기준

- `client/`에서 `./gradlew allTests`와 `./gradlew :web:jsBrowserDistribution`이 통과한다.
- 개발 서버(`http://localhost:19630`) + 헤드리스 Chrome으로 데스크톱(1440px) · 390px에서 분류 → 목록 → 검색 · 정렬 · 더 보기 → 상세 → 담기 → 장바구니가 돌고 콘솔 오류가 없다.
- 768px 이하에서 가로로 넘치지 않고, 키보드만으로 분류 패널 · 검색 · 더 보기 · 수량 · 담기 · 빼기를 한다.

## 규칙과 테스트

| 규칙 (F001) | 순수 함수 | 테스트 |
|---|---|---|
| 검색: 상품명 부분 일치, 대소문자 무시, trim 뒤 1~50자, 분류와 함께 (§5.2) | `demo` `productPage` | `ProductSearchTest` · `ContractTest` |
| 정렬 `LATEST`(기본) · `PRICE_ASC` · `PRICE_DESC`와 동률 순서 (§5.2) | `demo` `productOrder` | `ProductSearchTest` |
| 페이지: `size` 1~50 기본 20, `cursor`로 잇고 끝이면 `nextCursor` 없음, 틀린 값은 400 (§5.2 · §6) | `demo` `productPage` · `ProductCursor` | `ProductSearchTest` |
| 대표 이미지: 절대 URL 또는 `/` 경로, 없을 수 있음, 장바구니 줄 · 주문 줄의 사본 (§3 · §5.4 · §5.5) | `contract` `CommerceRules.isImageUrl` | `ContractTest` · `ProductSearchTest` |
| 담기는 기존 수량에 더하고 99에서 멈춘다 (§5.4의 `PUT`은 수량을 정한다) | `core` `CartRules.quantityAfterAdd` | `CatalogCartTest` |
| 무료 배송까지 남은 금액 (§2) | `core` `OrderAmounts.untilFreeShipping` | `CatalogCartTest` |
| 분류 경로 · 좁히기, 목록 주소의 `q` · `sort` | `core` `CategoryTree` · `ListParams` | `CatalogCartTest` |

## 기록

- **확인한 것** (2026-12-07, JDK 25, Windows):
  - `allTests`: 178건 통과 (`contract` 8 · `core` 27 · `demo` 54, 각각 jvm과 js).
  - `:web:jsBrowserDistribution`: 통과. `commerce-console.js` 약 975KiB (02는 854KB).
  - 개발 서버 + 헤드리스 Chrome(CDP) 시나리오 54건, 콘솔 오류 0건. 본 것: 첫 페이지 20개와 최신순, "더 보기" 뒤 31개와 새 첫 카드로 초점, 검색(`?q=`) · 낮은 가격순(`?sort=PRICE_ASC`) · 분류와 검색어 함께 · 검색어 지우기 · 결과 없음, 이미지가 없는 상품의 자리, "전체 분류" 패널(키보드로 열기 · Esc · 바깥 클릭), 분류 화면의 빵부스러기 · 옆 메뉴, 상세의 수량(범위 밖 안내) · 담기(로그인으로 갔다 돌아오기) · 같은 상품 다시 담기, 장바구니의 수량 · 빼기 · 금액 · 썸네일, 390px 가로 넘침 없음, 탭 순서, 본문 밀도(`comfortable`, 관리자 주소는 `compact`), 테마 전환.
  - 화면 (light): [전체 상품](03-buyer-catalog-cart/products-desktop.png) · [검색 + 정렬](03-buyer-catalog-cart/search-sort-desktop.png) · [전체 분류 패널](03-buyer-catalog-cart/category-panel-desktop.png) · [소분류](03-buyer-catalog-cart/category-leaf-desktop.png) · [상세](03-buyer-catalog-cart/product-desktop.png) · [장바구니](03-buyer-catalog-cart/cart-desktop.png)
  - 화면 (390px): [전체 상품](03-buyer-catalog-cart/products-mobile.png) · [전체 분류 패널](03-buyer-catalog-cart/category-panel-mobile.png) · [상세](03-buyer-catalog-cart/product-mobile.png) · [장바구니](03-buyer-catalog-cart/cart-mobile.png)
  - 화면 (dark): [전체 상품](03-buyer-catalog-cart/products-desktop-dark.png) · [장바구니](03-buyer-catalog-cart/cart-desktop-dark.png)
- **확인하지 못한 것**: 화면 낭독기(실제 읽기), Chrome 밖의 브라우저, 실제 사진 크기의 이미지가 느리게 오는 경우.
- **시드 이미지는 flux로 만들지 못했다. 자리 그림(SVG)이다.** 정한 모델은 flux인데, pollinations의 모델 목록이 `sana` 하나였고 `model=flux`로 요청한 응답도 `x-model-used: sana` · `X-Auth-Status: unauthenticated`였다 (인증 없는 접근에는 flux를 주지 않는다). 다른 모델로 바꾸지 않았다. 지금 이미지는 손으로 쓴 SVG 일곱 장(`client/web/src/jsMain/resources/images/products/`, 소분류 묶음마다 한 장, 장당 1KB 안팎)이고 어떤 생성 모델도 거치지 않았다. flux를 쓸 수 있게 되면 같은 폴더에 webp를 두고 `demo`의 `SeedImages`가 가리키는 이름만 바꾼다.
- **밀도는 화면마다 건다.** `Shell`이 `<main>`의 `data-density`를 라우트로 정한다: 관리자 주소는 `compact`, 나머지는 `comfortable`. 단계 05는 `Shell`을 고치지 않고 관리자 화면을 만들면 된다. `comfortable`은 디자인 시스템의 기본 수치와 같다(본문 14px · 컨트롤 36px). 한 단계 더 넓은 `spacious`(15px · 44px)도 있다.
- **강조색을 디자인 시스템의 brand 토큰으로 되돌렸다.** 단계 01의 노랑(`--ds-color-status-warning-*`)은 거래소 화면을 따른 것이었다. `accent-brand.css`를 지우고 `--cm-accent*`가 `--ds-color-brand-*`를 가리키게 했다.
- **F001에 더하면서 정한 값** (사용자가 정한 것은 "이미지 · 검색 · 정렬을 넣는다"까지다. 아래는 문서에 적어 둔 제안이고 백엔드를 만들기 전에 바꿀 수 있다):
  - 이미지는 상품마다 주소 하나(`image_url`, 없을 수 있음)이고 업로드 · 저장소는 없다. `ImageUrl`은 `http://` · `https://` 절대 URL 또는 `/`로 시작하는 경로, 1~2,048자, 공백 · 제어 문자 없음.
  - 검색어는 trim 뒤 1~50자이고 상품명만 본다. 빈 검색어는 검색하지 않은 것과 같다.
  - `size`는 1~50, 기본 20. 동률은 `LATEST`가 `product_id` 내림차순, 가격 정렬이 `product_id` 오름차순.
  - `cursor`는 서버가 준 문자열을 그대로 돌려보내는 값이다. 더미의 모양(`정렬 값~상품 번호`)은 더미의 사정이다.
- **F001의 다른 절과 맞춘 것**: `catalog.product.published.v1` 페이로드와 cart · order의 `product_copy`, 주문 줄에 `imageUrl`을 더했다 (필드 추가라 `v1` 그대로). M1 단계 00 · 01은 이미 끝난 단계라 표 · 페이로드에 `image_url`이 없다. 백엔드 할 일로 [M1 계획](../M1-core-loop.md)과 단계 파일에 올렸다.
- **검색어와 정렬은 주소에 있다** (`?q=` · `?sort=`). 뒤로 가기 · 새로 고침 · 주소 공유가 그대로 된다. 상단 검색창은 전체 상품에서 찾고, 분류를 바꾸면 검색어 · 정렬이 따라간다. "더 보기"로 이은 목록은 주소에 없어 새로 고치면 첫 페이지다.
- **담기.** F001의 `PUT /api/carts/me/lines/{productId}`는 수량을 정한다. 화면이 지금 장바구니의 수량에 더해 보내고 99에서 멈추며, 멈췄으면 그렇게 알린다. 로그인하지 않았으면 로그인 화면으로 갔다가 보던 상품으로 돌아온다.
- **만들지 않은 것**:
  - 주문하기. 장바구니의 버튼은 비활성이고 이유를 적어 뒀다 (단계 04).
  - 품절 표시. 재고는 공개 API에 없다 (F001 §6). 재고 0인 상품(P0004)도 담기고 주문에서 거절된다.
  - 비활성 분류에 남은 공개 상품(P0017)은 전체 목록 · 검색에 분류 표시 없이 나오고, 분류 화면으로는 갈 수 없다 (F001 §5.2 그대로).
- **개발 서버.** `--continuous`에 `clean`을 함께 주면 파일이 바뀔 때마다 `clean`이 다시 돌아 서버가 404를 낸다. `clean`은 따로 돌린다.
