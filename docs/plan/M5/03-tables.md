# M5-03. 표 일곱

> 근거: [F002 §5.1 · §5.2 · §5.3 · §5.5](../../design/F002-display-main.md) · [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md) · [ADR-0007](../../adr/0007-flyway-container-outside-apps.md). 선행: [01](01-scaffold.md).
> 끝나면: `commerce_display`에 F002 §5.1의 표 일곱이 있고, 표마다 Exposed `object`와 진짜 PostgreSQL로 본 왕복 테스트가 있다.

## 단계

- [x] 1. 마이그레이션 `infra/db/display/V2__display_tables.sql`: `promotion` · `exhibition` · `exhibition_product` · `product_copy` · `product_copy_backfill` · `sales_bucket` · `member_purchase`와 F002 §5.1의 인덱스 일곱
- [x] 2. 값의 종류: `DisplayStatus`(`domain/display/enums`) · `PromotionPlacement` · `BucketGranularity` · `BackfillSource`. `VARCHAR` + `enumerationByName`
- [x] 3. Exposed 표: `PromotionTable` · `ExhibitionTable` · `ExhibitionProductTable` · `ProductCopyTable` · `ProductCopyBackfillTable` · `SalesBucketTable` · `MemberPurchaseTable`
- [x] 4. 왕복 테스트: `PromotionTableTest` · `ExhibitionTableTest` · `ProductCopyTableTest` · `SalesBucketTableTest`. 제약 이름으로 본다
- [ ] 5. 표의 `toModel` · `assign`은 모델이 생기는 단계에서 더한다: 행사 · 기획전 · 상품 사본은 04에서, 채우기 기록은 06에서 더했다. 판매 07

## F002에 없어서 정한 것

- **ID 컬럼은 `VARCHAR(36)`이다.** `promotion_id` · `exhibition_id`는 앱이 만든 UUID의 소문자 문자열이고 CHECK가 꼴을 본다. 감사 컬럼의 `_by`(회원 ID)와 같은 표현이다.
- **상태와 시각의 짝.** `DRAFT`는 `published_at` · `ended_at`이 없다. `PUBLISHED`는 `published_at`이 있고 `ended_at`이 없다. `ENDED`는 `ended_at`이 있다. 초안을 버린 `ENDED`는 `published_at`이 없다 (`chk_<표>_status_times`).
- **`display_order` · `position`은 `SMALLINT`다.** 범위(0~999, 1~20)는 CHECK가 지킨다.
- **`sales_bucket.bucket_start`의 내림은 CHECK가 본다** (`chk_sales_bucket_start`). 분 버킷은 분으로, 시 버킷은 시로 내림한 UTC 시각만 받는다.
- **`product_copy_backfill.next_cursor`는 `TEXT`다.** `catalog`가 준 불투명 문자열을 길이를 가정하지 않고 그대로 둔다.
- **주소의 꼴은 DB가 보지 않는다.** `image_url` · `link_url`은 빈 값만 막고 꼴은 앱의 `ImageUrl` · `LinkUrl`이 본다 (`catalog`의 `product.image_url`과 같다).

## 확인 기준

- `./gradlew :services:display-service:test`가 통과한다.
- `./dev migrate display` 뒤 `./dev psql display`의 `\dt`에 표 아홉(`processed_event` · `outbox` 포함)이 보인다.
