# M1-00. 표 정의: 마이그레이션 · Exposed `object` · 왕복 테스트

> 근거: [F001 §5 · §9](../../design/F001-core-commerce-loop.md) (분류는 §5.2) · [ADR-0007](../../adr/0007-flyway-container-outside-apps.md) · [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md). 선행: M0.
> 끝나면: 서비스마다 F001 §5의 표가 `infra/db/<svc>/V2__*.sql` 이후의 V 파일로 올라가고, `<Agg>Table` 로 넣고 읽을 수 있으며, 주요 제약이 이름으로 판별된다.

도메인 모델 · VO · `toModel` / `assign` · 포트 · 어댑터는 이 단계에 없다. 모델과 VO가 생기는 단계(M1-01 이후)에서 같은 `<Agg>Table.kt` 파일에 `toModel` / `assign` 을 더한다.

## 단계

- [x] 1. catalog: `product` 표와 `product_id_seq` (`V2__product.sql`), `ProductTable`, `ProductStatus`, `ProductTableTest`
- [x] 1b. catalog: `category` 표와 `category_id_seq`, `product`에 `category_id` · `category_depth` (F001 §5.2)
  - `V3__category.sql`로 더한다 (V2는 고치지 않는다): `CREATE TABLE category`, `category_id_seq`, `ALTER TABLE product ADD COLUMN category_id` · `category_depth`와 CHECK · 복합 FK · 인덱스. V2는 로컬 dev DB에 이미 적용됐고, 적용된 V 파일을 고치면 Flyway 체크섬이 어긋난다. 마이그레이션은 앞으로만 간다.
  - 주의: `product`에 `NOT NULL` 컬럼을 더하므로 `product` 행이 없을 때만 된다(지금은 없다). 행이 있는 환경에서는 실패하는 게 정상이고, 그때는 기본값 없이 nullable로 더하고 → 값을 채우고 → `NOT NULL`을 거는 순서가 필요하다.
  - `category`: `category_id` `VARCHAR(10)` `^C[0-9]{4,9}$`, UNIQUE (`category_id`, `depth`), `depth` · `parent_id` · `parent_depth` 짝 CHECK, 복합 FK (`parent_id`, `parent_depth`) → (`category_id`, `depth`), 상태 · `deactivated_at` 짝 CHECK, 이름 부분 UNIQUE 인덱스 두 개, `idx_category_parent`
  - `product`: `category_depth` CHECK = 3, 복합 FK (`category_id`, `category_depth`) → `category` (`category_id`, `depth`), 공개 상품의 분류 인덱스
  - `CategoryTable` · `CategoryStatus` · `CategoryTableTest`(깊이 짝, 깊이 불일치 FK 거절, 형제 이름 · 대분류 이름 겹침, 소분류가 아닌 분류에 상품 FK 거절), `ProductTable` · `ProductTableTest`에 분류 컬럼
- [ ] 1c. catalog의 V 파일을 Flyway 경로로 적용해 확인한다. 그 전에는 테스트(embedded-postgres)로만 확인했다
  - [x] 홈서버: `infra/db/migrate.sh migrate`로 `commerce_catalog`에 V8까지 적용돼 있다
  - [ ] 로컬: `./dev migrate`
- [x] 2. user: `app_user` (감사 컬럼 포함, 단계 9). `V2__app_user.sql` · `UserTable` · `UserTableTest`가 PR #70으로 들어왔다. Flyway 경로로 적용하는 일(로컬 · 홈서버)은 [02](02-user.md) 단계 1에 남아 있다
- [x] 3. inventory: `stock_item` · `reservation` · `reservation_line` · `stock_event` (`version` 컬럼은 없다, F001 §5). `V2__inventory_tables.sql`, 표 정의 넷, `ReservationStatus` · `StockEventType`, 표 테스트 셋 (기록 3). Flyway 경로로 적용하는 일(로컬 · 홈서버)은 남아 있다
- [ ] 4. cart: `cart_line`(`added_at` · `updated_at`, 감사 컬럼 `created_by` · `updated_by` 포함, 단계 9) · `product_copy`
- [ ] 5. order: `orders` · `order_line` · `order_event` · `product_copy` (`version` 컬럼은 없다, F001 §5). `order_event.event_type`의 값 목록과 `detail`의 내용을 정해 F001 §5.5에 적는다
- [ ] 6. payment: `payable_order` · `payment`
- [ ] 7. shipping: `shipment` · `shipment_event`. `shipment_event.event_type`의 값 목록을 정해 F001 §5.7에 적는다

## F001이 바뀌어 더해진 일

- [ ] 8. 대표 이미지 · 상품 찾기 (F001 §5.2 · §5.4 · §5.5)
  - [x] catalog: `product.image_url`과 인덱스 `(published_at DESC, product_id DESC)` · `(price, product_id)`(둘 다 `WHERE status = 'PUBLISHED'`)를 새 마이그레이션으로 더한다. 이미 적용한 V 파일은 고치지 않는다 (`V6__product_image_and_search.sql`, `ProductTable.imageUrl`. [03](03-catalog-inventory.md) 단계 3)
  - [ ] cart · order: `product_copy.image_url`, `order_line.image_url` (단계 4 · 5에서 표를 처음 만드는 V 파일에 넣는다)
- [ ] 9. 감사 컬럼 (F001 §5 "감사 컬럼", [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md))
  - [x] catalog (`V7__audit_columns.sql`, 기록 9)
    - 새 V 파일로 `category` · `product`에 `created_by` · `updated_at` · `updated_by`를 더한다. V2~V6은 고치지 않는다
    - 행이 있는 환경(로컬 dev 시드, 홈서버)에서도 돌아야 한다: nullable로 더하고 → `updated_at = created_at`, `created_by = updated_by =` nil UUID로 채우고 → NOT NULL과 CHECK `updated_at >= created_at`을 건다
    - `CategoryTable` · `ProductTable`에 세 컬럼, `CategoryTableTest` · `ProductTableTest`에 왕복과 CHECK 거절. `CategoryFixtures` 등 테스트 시드가 값을 채운다
    - `infra/seed/dev/generate.mjs`가 감사 컬럼을 채워 `catalog.sql`을 다시 만든다 (`updated_at`은 등록 시각, 공개된 상품은 공개 시각. `_by`는 nil UUID)
  - [x] user: `app_user`(단계 2). 처음 만드는 V 파일(`V2__app_user.sql`)에 넣었다
  - [ ] cart: `cart_line`(단계 4). 처음 만드는 V 파일에 넣는다. `created_at`을 따로 두지 않고 `added_at`을 쓴다
  - inventory · order · payment · shipping의 표(단계 3 · 5 · 6 · 7)에는 두지 않는다

## 기록

### 1. catalog (2026-12-04)

- F001에 없던 것을 정했다: `product_id` `VARCHAR(10)`(`P` + 숫자 4~9자리), `name` `VARCHAR(100)` 공백만은 안 됨, `description` `TEXT NOT NULL`, `status` `VARCHAR(16)`.
- `created_at` · `published_at` 은 DB 기본값을 두지 않는다. 시각은 앱이 `Clock` 으로 정해 넣는다.
- 상태와 공개 시각은 양쪽으로 짝이다: `chk_product_published_at` = (`PUBLISHED` ⇔ `published_at` 있음). 공개 시각은 등록 시각보다 이르지 않다(`chk_product_published_order`).
- 번호 매기기용 `product_id_seq`(1 ~ 999999999)만 만들었다. `P` + 0 채움 서식은 어댑터가 한다.
- 상품 공개 목록 조회용 부분 인덱스 `idx_product_published`.
- `enumerationByName` 이 enum 을 요구해서 `domain/product/enums/ProductStatus` 하나만 만들었다.
- 확인: `./gradlew build` 통과(`ProductTableTest` 10개, `CatalogArchitectureTest`). 로컬 `./dev up` 은 docker 가 없어 하지 못했다. 홈서버 DB에는 적용하지 않았다.

### 1b. catalog 분류 (2026-12-05)

- `V3__category.sql` 로 더했다. V2 는 고치지 않았다.
- F001에 없던 것을 정했다: `category_id` `VARCHAR(10)`(`C` + 숫자 4~9자리), `name` `VARCHAR(50)` 공백만은 안 됨, `depth` · `parent_depth` · `product.category_depth` `SMALLINT`, `status` `VARCHAR(16)`. 시각은 상품과 같이 DB 기본값 없이 앱이 넣는다.
- 제약 이름: `pk_category`, `uq_category_category_id_depth`(복합 FK 대상), `chk_category_category_id`, `chk_category_depth`(1~3), `chk_category_parent`(깊이 · 상위 분류 · 상위 깊이 짝), `fk_category_parent`, `chk_category_name`, `chk_category_status`, `chk_category_deactivated_at`(`INACTIVE` ⇔ `deactivated_at` 있음), `chk_category_deactivated_order`. 부분 UNIQUE 인덱스 `uq_category_sibling_name` · `uq_category_root_name`, 인덱스 `idx_category_parent`.
- `product`: `chk_product_category_depth`(= 3), `fk_product_category`, 인덱스 `idx_product_category_published`.
- 깊이 범위와 짝 CHECK를 나눴다. CHECK는 이름 순으로 검사되므로 깊이가 범위 밖이면 `chk_category_depth` 가 먼저 걸린다.
- 단계 1처럼 표 정의까지만 만들었다: `CategoryStatus`, `CategoryTable`, `ProductTable` 의 `categoryId` · `categoryDepth`. `CategoryModel` · VO · `toModel` / `assign` 은 M1-01 이후.
- 테스트 시드 `CategoryFixtures`(대 `C0001` · 중 `C0002` · 소 `C0003`)를 두고 `ProductTableTest` 의 기존 케이스가 소분류 `C0003` 에 상품을 붙이게 고쳤다.
- 확인: `./gradlew :services:catalog-service:spotlessCheck :services:catalog-service:build` 통과(`CategoryTableTest` 17개 → V4 뒤 19개, `ProductTableTest` 13개, `CatalogArchitectureTest` 22개). 로컬 `./dev up` 은 docker 데몬이 꺼져 있어 하지 못했다. 홈서버 DB에는 적용하지 않았다.
- 이어서 `V4__category_name_trimmed.sql` 로 `chk_category_name_trimmed`(`name = btrim(name, E' \t\n\r\f\x0B')`)를 더했다. V3 은 고치지 않았다. 공백만 다른 형제 이름을 부분 UNIQUE 인덱스가 막게 하려는 것이다 (F001 §5.2).
- 같은 꼴로 `V5__product_name_trimmed.sql` 로 `chk_product_name_trimmed`(`name = btrim(name, E' \t\n\r\f\x0B')`)를 더했다. V2 는 고치지 않았다. `ProductTableTest` 13개 → 15개.

### 3. inventory (2026-12-14)

- `V2__inventory_tables.sql`로 표 넷을 더했다. V1은 고치지 않았다. 감사 컬럼 · `version` 컬럼은 없다.
- F001에 없던 것을 정했다.
  - 타입: `product_id` `VARCHAR(10)`, `order_id` · `user_id` `VARCHAR(36)`, 수량 · 델타 · `seq` `BIGINT`, `status` · `event_type` `VARCHAR(16)`, `ref_id` `VARCHAR(64)`, 시각 `TIMESTAMPTZ`(DB 기본값 없음).
  - `ref_id`는 64자다. `orderId`(36자)와 입고의 `Idempotency-Key`를 함께 담는다. 그래서 입고 요청의 `Idempotency-Key`는 64자 이하여야 한다. F001 §6은 키의 길이를 정하지 않았다. 입고 API를 만드는 단계([03](03-catalog-inventory.md))에서 헤더 검증과 함께 F001 §6에 적는다. DB는 비어 있지 않은지만 본다.
  - ID의 꼴: `stock_item.product_id`만 CHECK(`^P[0-9]{4,9}$`)로 본다. `order_id` · `user_id`의 UUID 꼴은 `app_user.user_id`처럼 앱의 값 타입(`OrderId` · `UserId`)이 검증하고 DB는 보지 않는다. `UserId`가 대문자 UUID도 받으므로 소문자만 받는 CHECK를 두면 값 타입과 어긋난다.
  - FK: 같은 DB 안의 셋을 둔다. `reservation_line.order_id` → `reservation`, `reservation_line.product_id` → `stock_item`, `stock_event.product_id` → `stock_item`. 예약 · 원장 줄은 재고 행이 있는 상품에만 생긴다(재고 행이 없으면 `UNKNOWN_PRODUCT` 거절 · 입고 404). 주문 · 회원 · 상품 원본은 다른 DB라 FK가 없다.
  - 상태와 닫은 시각은 양쪽으로 짝이다: `chk_reservation_closed_at` = (`COMMITTED` · `RELEASED` ⇔ `closed_at` 있음). 닫은 시각은 예약 시각보다 이르지 않다.
  - 원장의 종류별 델타 부호(F001 §5.3 원장 표)를 `chk_stock_event_type_deltas` 하나로 지킨다: `RECEIVE` (`> 0`, 0), `RESERVE` (`< 0`, `-available_delta`), `RELEASE` (`> 0`, `-available_delta`), `COMMIT` (0, `< 0`). 수량 0인 줄은 들어가지 않는다. `seq`는 1부터다.
  - 인덱스는 PK · UNIQUE가 만드는 것뿐이다. 조회는 모두 PK(상품 · 주문)로 한다.
- 제약 이름.
  - `stock_item`: `pk_stock_item`, `chk_stock_item_product_id`, `chk_stock_item_available_quantity`, `chk_stock_item_reserved_quantity`.
  - `reservation`: `pk_reservation`, `chk_reservation_status`, `chk_reservation_closed_at`, `chk_reservation_closed_order`.
  - `reservation_line`: `pk_reservation_line`, `fk_reservation_line_reservation`, `fk_reservation_line_stock_item`, `chk_reservation_line_quantity`.
  - `stock_event`: `pk_stock_event`, `uq_stock_event_type_ref_product`, `fk_stock_event_stock_item`, `chk_stock_event_seq`, `chk_stock_event_event_type`, `chk_stock_event_ref_id`, `chk_stock_event_type_deltas`.
- 목록에 없는 상태 · 종류 문자열은 짝 CHECK가 아니라 `chk_reservation_status` · `chk_stock_event_event_type`에 걸리게 짝 CHECK를 썼다 (모르는 값은 짝 CHECK를 통과한다).
- 애그리거트는 둘이다: `stockitem`(`stock_item` · `stock_event`)과 `reservation`(`reservation` · `reservation_line`). 표 정의는 `StockItemTable` · `StockEventTable` · `ReservationTable` · `ReservationLineTable`이고, 핸들러가 판별에 쓸 제약 이름을 상수로 두었다(`StockItemTable.CHK_AVAILABLE_QUANTITY` · `CHK_RESERVED_QUANTITY`, `StockEventTable.PK` · `UQ_TYPE_REF_PRODUCT`, `ReservationTable.PK`).
- `enumerationByName`이 요구하는 enum 둘만 만들었다: `domain/reservation/enums/ReservationStatus`(`RESERVED` · `COMMITTED` · `RELEASED`), `domain/stockitem/enums/StockEventType`(`RECEIVE` · `RESERVE` · `RELEASE` · `COMMIT`). 모델 · VO · `toModel` / `assign` · 포트 · 어댑터는 없다.
- 테스트: `StockItemTableTest` 6개, `StockEventTableTest` 13개, `ReservationTableTest` 12개. 시드는 `InventoryFixtures`.
- 확인: `./gradlew :services:inventory-service:spotlessApply :services:inventory-service:test` 통과(55개, `InventoryArchitectureTest` 포함). 다른 모듈은 돌리지 않았다(`libs`를 고치지 않았다). 로컬 `./dev migrate`와 홈서버 DB에는 적용하지 않았다.

### 9. 감사 컬럼: catalog (2026-12-13)

- `V7__audit_columns.sql`로 `category` · `product`에 `created_by` · `updated_at` · `updated_by`를 더했다. V2~V6은 고치지 않았다. nullable로 더하고 → 있는 행을 `updated_at = created_at`, `created_by = updated_by =` nil UUID로 채우고 → NOT NULL과 CHECK를 걸었다.
- F001에 없던 것을 정했다: `_by`는 `VARCHAR(36)`이다 (다른 ID 컬럼처럼 문자열, `UserId`가 감싼 값 그대로). 꼴의 CHECK는 두지 않았다 (ADR-0016: DB는 `updated_at >= created_at`만 지킨다). 제약 이름은 `chk_category_updated_order` · `chk_product_updated_order`.
- 있는 행 가운데 공개된 상품 · 비활성 분류도 `updated_at = created_at`으로 채운다 (ADR-0016 그대로). 그 행은 상태 시각(`published_at` · `deactivated_at`)이 `updated_at`보다 늦다. dev 시드 SQL은 공개된 상품의 `updated_at`을 공개 시각으로 넣으므로, V7 전에 시드를 넣은 DB와 뒤에 넣은 DB의 값이 다르다.
- `CategoryTable` · `ProductTable`에 세 컬럼과 `toModel` / `assign`. `CategoryTableTest` · `ProductTableTest`에 왕복과 CHECK 거절, `AuditColumnsMigrationTest`가 V1~V6에 행을 넣은 뒤 V7을 적용해 채우기와 NOT NULL을 본다. 테스트 시드(`CategoryFixtures` · `ProductFixtures`)가 값을 채운다.
- `infra/seed/dev/generate.mjs`가 감사 컬럼을 채우고 `catalog.sql`을 다시 만들었다. 다시 만든 SQL이 V1~V7 스키마에 들어가는 것(두 번 돌려도 분류 33 · 상품 92)을 embedded-postgres로 한 번 확인했다.
- 확인: `./gradlew :services:catalog-service:test` 통과(191개), `node infra/seed/dev/generate.mjs --check` 통과. 로컬 `./dev migrate`와 홈서버 DB에는 적용하지 않았다.
- 남은 것: user · cart의 표(단계 2 · 4).
