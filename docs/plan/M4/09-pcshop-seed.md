# M4-09. 가게 컨셉: 컴퓨터 주변기기 · 부품 전문점

> 근거: [F001 §2 · §3 · §5.2 · §5.3 · §5.7 · §6 · §8.1](../../design/F001-core-commerce-loop.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [M4 "화면 기준"](../M4-console.md) · [infra/seed/README.md](../../../infra/seed/README.md). 선행: M4-05.
> 끝나면: 가게의 처음 데이터가 저장소에 한 벌 있고, 백엔드에는 관리자 API로, 콘솔의 더미에는 생성물로 같은 데이터가 들어간다. 콘솔의 가게 이름 · 문구 · 상품이 컴퓨터 주변기기 · 부품 가게다.

## 단계

- [x] 1. F001: 배송 줄 사본(`shipment_line`, `order.paid`의 `lines[]`), 재고 여러 건 조회, 이름 · 설명 · 송장 번호의 길이 규칙, 배송 목록의 순서. ADR-0010의 표, M1 계획의 백엔드 할 일 (Claude, 문서 커밋을 따로 둔다)
- [x] 2. `infra/seed`: `catalog.json`(대 2 · 중 8 · 소 23 · 상품 92), `seed.sh`, `README.md` (Claude, 데이터 커밋을 따로 둔다)
- [x] 3. `demo`: `SeedCatalog.kt` 생성(`:demo:generateSeed`)과 어긋남 테스트, `DemoSeed`를 새 데이터로, 저장본 `version` 3, 규칙 테스트의 전용 카탈로그(`FixtureCatalog`), 옛 자리 그림 일곱 장과 `SeedImages` 삭제 (Claude)
- [x] 4. `contract` · `core` · `demo` · `web`: 분류 이름 1~30자, 상품 이름 1~100자, 설명 0~1,000자, 송장 번호 형식 (Claude)
- [x] 5. `core` · `web`: 가게 이름 · 검색창 안내 · 빈 화면 문구(`ShopText`) (Claude)
- [x] 6. 상품 그림 91장 (`client/web/src/jsMain/resources/images/products/<slug>.webp`) (Claude, [M4-08](08-main-display.md)의 단계 6에서 넣었다)
- [x] 7. `client/README.md`, 확인과 스크린샷 (Claude)

## 확인 기준

- `client/`에서 `./gradlew clean allTests :web:jsBrowserDistribution`이 통과한다.
- 개발 서버(`http://localhost:19630`) + 헤드리스 Chrome으로 구매자 한 바퀴와 관리자 화면이 데스크톱(1440px) · 390px에서 돌고 콘솔 오류가 없다.
- 루트 `./gradlew help`가 깨지지 않는다.
- `infra/seed/seed.sh`가 문법 검사를 지나고, 가짜 관리자 API에 두 번 돌려 두 번째에 아무것도 더하지 않는다.

## 규칙과 테스트

| 규칙 | 순수 함수 · 자리 | 테스트 |
|---|---|---|
| 가게 데이터의 정본은 `infra/seed/catalog.json`이고 더미의 `SeedCatalog.kt`는 거기서 만든다 | `demo` `:demo:generateSeed` | `SeedCatalogFileTest`(jvm) |
| 분류는 세 단계이고 소분류에만 상품이 붙는다. 이름 · 설명 · 가격 · `imageUrl`이 F001 §2 · §3을 지킨다 | `demo` `SeedCatalog` | `SeedCatalogTest` |
| 더미 시드가 분류 · 상품 · 재고를 빠짐없이 넣는다. 공개 전 상품에는 재고 행이 없다 (§8.1) | `demo` `DemoSeed.state` | `SeedCatalogTest` |
| 상품은 소분류마다 한 바퀴씩 넣어 최신순 첫 화면에 분류가 섞인다 | `demo` `DemoSeed.state` | `SeedCatalogTest` |
| 분류 이름 1~30자, 상품 이름 1~100자, 설명 0~1,000자 (§2 · §3) | `contract` `isCategoryName` · `isProductName` · `isProductDescription`, `core` `CategoryRules.name` · `ProductRules.problems` | `ContractTest` · `AdminTest` · `CatalogTest` |
| 송장 번호는 영문 대문자 · 숫자 · 하이픈 1~30자 (§2 · §3) | `contract` `isTrackingNo`, `core` `ShipmentRules.trackingNo` | `ContractTest` · `AdminTest` · `PaymentShipmentTest` |

## 기록

- **확인한 것** (2026-12-08, JDK 25, Windows):
  - `clean allTests`: 255건 통과 (`contract` 12 · `core` 49 · `demo` 66, 각각 jvm과 js. `demo`의 jvm은 `SeedCatalogFileTest`가 하나 더 있다).
  - `:web:jsBrowserDistribution`: 통과. `commerce-console.js` 약 1.23MiB (05는 1.21MiB).
  - 루트 `./gradlew help`: 통과.
  - `SeedCatalogFileTest`는 `catalog.json`의 가격 하나를 바꾸면 실패한다 (바꿔 보고 되돌렸다).
  - 개발 서버 + 헤드리스 Chrome(CDP) 시나리오 41건 통과. 본 것: 제목과 상단의 가게 이름, 첫 화면 20개와 분류가 섞인 것, "더 보기" 40개, 검색창 안내, "모니터" 검색 12건, 없는 검색어의 빈 화면 문구, 대분류 → 중분류 → 소분류(그래픽카드 4개), 높은 가격순, 상세, 로그인 전 담기 → 로그인 → 보던 상품, 장바구니 두 줄과 무료 배송, 주문서, 결제 거절 뒤 다시 결제, 배송 조회, 주문 내역, 품절 상품(무선 이어폰) 주문의 거절, 빈 장바구니 문구, 회원이 연 관리자 주소, 관리자 분류 · 상품 · 공개 전 필터 · 재고, 분류 이름 칸의 `maxlength`, 송장 번호 형식 오류, 출고, 배송 완료, 390px에서 가로 넘침 없음(첫 화면 · 분류 · 상세 · 주문 내역 · 주문 상세 · 관리자 넷).
  - `seed.sh`: `bash -n` 통과. `--dry-run`이 분류 33개 · 상품 92개의 요청을 순서대로 적는다. env 없이 돌리면 `SEED_BASE_URL 이 필요하다`로 멈춘다. 가짜 관리자 API(로그인 · 분류 나무 · 상품 목록의 커서 페이지 · 등록 · 공개 · 공개 1.5초 뒤에 생기는 재고 행 · 입고의 멱등)에 두 번 돌렸다. 첫 번째: 분류 +33, 상품 +92, 공개 91, 입고 88건, 재고 합 4,447(`catalog.json`의 공개 상품 `stock` 합과 같다). 두 번째: 분류 +0, 상품 +0, 공개 0, 재고 합 4,447 그대로. 틀린 비밀번호는 401을 적고 1로 끝난다.
  - 화면 (light, 그림이 들어오기 전): [첫 화면](09-pcshop-seed/home-desktop.png) · [검색](09-pcshop-seed/search-desktop.png) · [빈 검색](09-pcshop-seed/search-empty-desktop.png) · [소분류](09-pcshop-seed/category-desktop.png) · [상세](09-pcshop-seed/product-desktop.png) · [장바구니](09-pcshop-seed/cart-desktop.png) · [빈 장바구니](09-pcshop-seed/cart-empty-desktop.png) · [결제한 주문](09-pcshop-seed/order-paid-desktop.png) · [거절된 주문](09-pcshop-seed/order-rejected-desktop.png) · [관리자 분류](09-pcshop-seed/admin-categories-desktop.png) · [관리자 상품](09-pcshop-seed/admin-products-desktop.png) · [관리자 재고](09-pcshop-seed/admin-inventory-desktop.png) · [송장 번호 오류](09-pcshop-seed/admin-shipments-tracking-error-desktop.png)
  - 화면 (390px): [첫 화면](09-pcshop-seed/home-mobile.png) · [상세](09-pcshop-seed/product-mobile.png) · [관리자 상품](09-pcshop-seed/admin-products-mobile.png)
- **확인하지 못한 것**:
  - **이 단계의 시나리오 41건을 그림이 들어온 뒤 다시 돌리지 못했다.** 그림을 넣은 뒤의 확인은 M4-08의 시나리오 33건(콘솔 오류 0건)과 전체 상품 목록 · 검색 · 관리자 상품 표에서 깨진 그림이 없는 것까지다. 위 화면 16장은 그림이 들어오기 전의 것이다.
  - **`seed.sh`를 진짜 백엔드에 돌려 보지 못했다.** 관리자 API(분류 · 상품 · 입고)와 로그인이 아직 없다 (M1 02 · 03). 요청 · 응답 본문의 필드 이름은 F001 §6의 요지와 콘솔 `core`의 화면 모델에서 짐작한 것이다 (`infra/seed/README.md`에 목록). 공개 뒤 재고 행을 기다리는 재시도는 가짜 서버로만 봤다.
  - macOS의 bash 3.2(`declare -A`가 없다), `jq` 1.6 이전.
- **정본은 `infra/seed/catalog.json` 하나다.** `client/`는 독립 빌드라 그 파일을 실행 중에 읽지 못한다. `libs/contracts`의 `topics.txt`와 같은 방식으로, 생성 태스크(`:demo:generateSeed`)가 `SeedCatalog.kt`를 만들어 커밋해 두고 jvm 테스트가 파일과 비교한다. 방향은 반대다: 토픽은 Kotlin이 정본이고 텍스트가 생성물, 시드는 JSON이 정본이고 Kotlin이 생성물이다.
- **자리는 `infra/seed/`다.** 백엔드에 넣는 스크립트가 `infra/`의 다른 스크립트(`db/migrate.sh` · `kafka/create-topics.sh`)와 같은 종류이고, 데이터는 그 스크립트의 입력이다.
- **규칙 테스트를 가게 데이터에서 떼었다.** 01~05의 `demo` 테스트는 옛 시드의 ID · 가격 · 재고 · 비활성 분류에 촘촘히 기대고 있었다 (`P0004`가 품절, `C0020`이 닫힌 대분류, 상품 금액 37,800원). 그 나무를 테스트 전용 `FixtureCatalog`로 옮기고 `DemoCommerceApi`에 시드를 넣는 내부 생성자를 두었다. 규칙 테스트의 데이터는 과일 · 생활용품 그대로다. 가게 데이터는 `SeedCatalogTest`가 따로 본다. 가게 데이터에는 비활성 분류가 없다.
- **넣는 순서.** 소분류마다 첫 상품부터 한 바퀴씩 돈다. 파일 순서대로 넣으면 최신순 첫 화면이 마지막 소분류 다섯의 상품으로 찬다. `seed.sh`도 같은 순서다.
- **저장본 `version`을 3으로 올렸다.** 옛 시드로 만든 브라우저 저장본은 버리고 새 시드에서 시작한다.
- **이름을 고친 상품 하나.** 원본의 "벨크로 케이블 타이"는 상표라 "찍찍이 케이블 타이 50개"로 바꿨다. "썬더볼트 독"은 HDMI · USB-C처럼 연결 규격을 가리키는 말로 보고 두었다.
- **가게 이름은 "모의 PC 상점"이다.** 실제 쇼핑몰과 헷갈리지 않게 "모의"를 붙였다. 상단의 아이콘은 `cpu`다. 화면 구성 · 토큰 · 밀도는 그대로다 (M4 "화면 기준").
- **가게 이름을 "Takt"로 바꿨다** (2026-12-09). "모의 ~"라는 이름은 현실감이 없어 가게로 읽히지 않았다. 표기는 영문 워드마크 "Takt", 읽기는 "탁트"이고 뜻은 독일어 · 북유럽어의 박자 · 주기다(클럭 주파수가 Taktfrequenz). 실제로 팔지 않는다는 사실은 이름 대신 바닥글이 밝힌다: "Takt는 포트폴리오로 만든 가게입니다. 실제 결제와 배송은 이루어지지 않습니다." 바닥글은 백엔드 모드와 상관없이 나오고, 더미 백엔드 · 브라우저 저장 얘기는 뺐다(gateway · mixed 모드에서는 틀린 말이다). `index.html`의 제목과 설명에서도 "모의"를 뺐다. 아이콘 `cpu` · 색 · 구성은 그대로다.
- **F001의 길이 규칙을 콘솔에 옮겼다.** 칸마다 `maxlength`를 걸고, 송장 번호는 형식이 틀리면 칸 아래에 규칙을 보인다. 소문자를 대문자로 바꿔 주지 않는다.
- **콘솔에 아직 옮기지 않은 F001 결정** (화면이 바뀌는 일이라 다음 단계): 관리자 배송 목록의 배송 줄(`lines[]`)과 `READY`일 때 오래된 것부터의 순서, 재고 여러 건 조회(`GET /api/admin/inventory?productIds=`)로 재고 화면의 호출을 줄이는 것.
- **상품 그림**은 FLUX.2-klein-9B(비상업 라이선스)로 만든 생성 그림이다. 512px PNG를 256px webp로 줄여 넣었다 (91장, 약 210KiB).
