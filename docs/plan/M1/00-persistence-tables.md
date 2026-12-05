# M1-00. 표 정의: 마이그레이션 · Exposed `object` · 왕복 테스트

> 근거: [F001 §5 · §9](../../design/F001-core-commerce-loop.md) (분류는 §5.2). 선행: M0.
> 끝나면: 서비스마다 F001 §5의 표가 `infra/db/<svc>/V2__*.sql` 이후의 V 파일로 올라가고, `<Agg>Table` 로 넣고 읽을 수 있으며, 주요 제약이 이름으로 판별된다.

도메인 모델 · VO · `toModel` / `assign` · 포트 · 어댑터는 이 단계에 없다. 모델과 VO가 생기는 단계(M1-01 이후)에서 같은 `<Agg>Table.kt` 파일에 `toModel` / `assign` 을 더한다.

## 단계

- [x] 1. catalog: `product` 표와 `product_id_seq` (`V2__product.sql`), `ProductTable`, `ProductStatus`, `ProductTableTest`
- [ ] 1b. catalog: `category` 표와 `category_id_seq`, `product`에 `category_id` · `category_depth` (F001 §5.2)
  - `V3__category.sql`로 더한다 (V2는 고치지 않는다): `CREATE TABLE category`, `category_id_seq`, `ALTER TABLE product ADD COLUMN category_id` · `category_depth`와 CHECK · 복합 FK · 인덱스. V2는 로컬 dev DB에 이미 적용됐고, 적용된 V 파일을 고치면 Flyway 체크섬이 어긋난다. 마이그레이션은 앞으로만 간다.
  - 주의: `product`에 `NOT NULL` 컬럼을 더하므로 `product` 행이 없을 때만 된다(지금은 없다). 행이 있는 환경에서는 실패하는 게 정상이고, 그때는 기본값 없이 nullable로 더하고 → 값을 채우고 → `NOT NULL`을 거는 순서가 필요하다.
  - `category`: `category_id` `VARCHAR(10)` `^C[0-9]{4,9}$`, UNIQUE (`category_id`, `depth`), `depth` · `parent_id` · `parent_depth` 짝 CHECK, 복합 FK (`parent_id`, `parent_depth`) → (`category_id`, `depth`), 상태 · `deactivated_at` 짝 CHECK, 이름 부분 UNIQUE 인덱스 두 개, `idx_category_parent`
  - `product`: `category_depth` CHECK = 3, 복합 FK (`category_id`, `category_depth`) → `category` (`category_id`, `depth`), 공개 상품의 분류 인덱스
  - `CategoryTable` · `CategoryStatus` · `CategoryTableTest`(깊이 짝, 깊이 불일치 FK 거절, 형제 이름 · 대분류 이름 겹침, 소분류가 아닌 분류에 상품 FK 거절), `ProductTable` · `ProductTableTest`에 분류 컬럼
- [ ] 2. user: `app_user`
- [ ] 3. inventory: `stock_item` · `reservation` · `reservation_line` · `stock_event`
- [ ] 4. cart: `cart_line` · `product_copy`
- [ ] 5. order: `orders` · `order_line` · `order_event` · `product_copy` …
- [ ] 6. payment
- [ ] 7. shipping

## 기록

### 1. catalog (2026-12-04)

- F001에 없던 것을 정했다: `product_id` `VARCHAR(10)`(`P` + 숫자 4~9자리), `name` `VARCHAR(100)` 공백만은 안 됨, `description` `TEXT NOT NULL`, `status` `VARCHAR(16)`.
- `created_at` · `published_at` 은 DB 기본값을 두지 않는다. 시각은 앱이 `Clock` 으로 정해 넣는다.
- 상태와 공개 시각은 양쪽으로 짝이다: `chk_product_published_at` = (`PUBLISHED` ⇔ `published_at` 있음). 공개 시각은 등록 시각보다 이르지 않다(`chk_product_published_order`).
- 번호 매기기용 `product_id_seq`(1 ~ 999999999)만 만들었다. `P` + 0 채움 서식은 어댑터가 한다.
- 상품 공개 목록 조회용 부분 인덱스 `idx_product_published`.
- `enumerationByName` 이 enum 을 요구해서 `domain/product/enums/ProductStatus` 하나만 만들었다.
- 확인: `./gradlew build` 통과(`ProductTableTest` 10개, `CatalogArchitectureTest`). 로컬 `./dev up` 은 docker 가 없어 하지 못했다. 홈서버 DB에는 적용하지 않았다.
