# M1-03. catalog · inventory: 분류 · 상품 · 재고

> 근거: [F001 §2 · §3 · §5.2 · §5.3 · §6 · §7](../../design/F001-core-commerce-loop.md) · [ADR-0006](../../adr/0006-api-version-by-header.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md) · [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md). 선행: 00 · 01 · 02.
> 끝나면: 관리자가 분류를 만들고 상품을 등록 · 공개하고 입고한다. 누구나 분류 나무를 보고 상품을 찾는다. `inventory`가 `product.published`를 받아 재고 행을 만든다.

## 단계

- [x] 1. F001 §6: 응답 본문의 틀(`data` · `error`)과 `catalog` 공개 조회 셋의 응답 모양
- [x] 2. 값 타입: `libs/contracts/vo`의 `ProductId` · `CategoryId` · `ImageUrl` · `Money`(01의 단계 1 · 6 · 7 가운데 조회가 쓰는 넷), `catalog`의 `CategoryName`(1~30자) · `ProductName`(1~100자) · `ProductDescription`(0~1,000자) + 단위 테스트
- [x] 3. `infra/db/catalog/V6`: `product.image_url`, 상품 찾기의 부분 인덱스 둘(`idx_product_published_latest` · `idx_product_published_price`). `ProductTable`의 `imageUrl`, 왕복 테스트
- [x] 4. catalog 공개 조회: `GET /api/categories`(`CategoryQueryWebAdapter`), `GET /api/products` · `GET /api/products/{productId}`(`ProductQueryWebAdapter`). `query { }`로 읽는다
- [x] 5. gateway: `GET /api/categories`를 토큰 없이 통과시키고 catalog 라우트에 `/api/categories/**`를 더한다
- [x] 6. catalog 명령: 분류 생성 · 이름 변경 · 비활성화, 상품 등록 · 공개, `product.published` outbox (`CategoryAdminCommandWebAdapter` · `ProductAdminCommandWebAdapter`)
  - [x] 분류 생성 `POST /api/admin/categories` (`CreateCategoryUseCase` · `CategoryCommandHandler` · `CategoryCommandPersistencePort`). 나머지 명령이 따라 쓸 본보기다
  - [x] 분류 이름 변경 `PATCH /api/admin/categories/{categoryId}` · 비활성화 `POST /api/admin/categories/{categoryId}/deactivate` (`RenameCategoryUseCase` · `DeactivateCategoryUseCase`). 예외는 애그리거트별 `domain/<aggregate>/exception`, `InvalidRequestException`은 `shared/web/common`으로 옮겼다
  - [x] 상품 등록 `POST /api/admin/products` (`CreateProductUseCase` · `ProductCommandHandler` · `ProductCommandPersistencePort`). persistence 포트는 애그리거트마다 한 파일(`<Agg>PersistencePorts.kt`)에 command · query 인터페이스를 함께 둔다
  - [x] 행위자와 감사 컬럼 (F001 §5 "감사 컬럼" · §6, [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md)). 상품 공개보다 먼저 한다. 공개도 `product`를 고치므로 처음부터 행위자를 싣고 만든다. 선행: [00](00-persistence-tables.md) 단계 9의 catalog 마이그레이션
    - `CategoryAdminCommandWebAdapter` · `ProductAdminCommandWebAdapter`가 `X-User-Id`를 `UserId`로 읽어 커맨드의 `actorId`에 넣는다. 틀린 값은 400 `INVALID_REQUEST`
    - `CategoryModel` · `ProductModel`에 `createdBy` · `updatedAt` · `updatedBy`. 만들 때 `updated_*`를 `created_*`와 같게, 이름 변경 · 비활성화는 `updated_*`를 그 명령의 `Clock` 시각 · 행위자로
    - `toModel` / `assign`, 이미 만든 명령 넷(분류 생성 · 이름 변경 · 비활성화, 상품 등록)의 커맨드 · 핸들러 · 테스트
    - 이미 비활성인 분류의 비활성화는 감사 컬럼을 바꾸지 않는다
  - [x] 상품 공개 `POST /api/admin/products/{productId}/publish` (`PublishProductUseCase` · `ProductMessagePort`), `product.published` outbox. `published_at`과 `updated_at`은 같은 시각이고 `updated_by`는 행위자다. 페이로드에는 감사 값을 싣지 않는다
- [x] 7. catalog 관리자 조회: `GET /api/admin/categories`, `GET /api/admin/products`. 관리자 목록의 인덱스 `product (created_at DESC, product_id DESC)`. 이 인덱스(V8)는 운영 DB에도 적용돼 있다 ([00](00-persistence-tables.md) 단계 1c)
- [x] 8. 길이 규칙의 DB CHECK: `category.name` 30자 · `product.name` 100자 · `product.description` 1,000자 (`char_length`, 새 마이그레이션. V6은 대표 이미지 · 상품 찾기 인덱스가 썼다)
- [ ] 9. inventory: 재고 행 만들기(`product.published` 소비), 입고, 재고 조회
- [x] 10. gateway: `/api/admin/categories/**` 라우트, 관리자 목록의 `GET` 확인 ([M1 계획](../M1-core-loop.md) "03의 gateway · 경로 할 일")

## 확인 기준

- `./gradlew :libs:contracts:test :services:catalog-service:test :platform:api-gateway:test` 통과.
- 상품 찾기의 쿼리는 진짜 PostgreSQL에서 본다: 정렬 셋, 동률, 페이지를 이어 붙였을 때 겹침 · 누락 없음, 검색어의 `%` · `_` · `\`, 대 · 중 · 소분류 거르기, 비활성 소분류 빼기 (`ProductPersistencePortAdaptersTest`).
- gateway를 거쳐 세 조회가 200이고, 없는 상품 · 분류는 404, 틀린 값은 400이다.
- 관리자 명령 뒤 그 행의 `updated_at` · `updated_by`가 명령의 시각 · 행위자이고, `created_at` · `created_by`는 그대로다 (핸들러 테스트, 진짜 PostgreSQL).

## 조회를 직접 띄워 보기

명령 쪽이 없는 동안은 dev 시드로 데이터를 넣는다 ([infra/seed/dev/README.md](../../../infra/seed/dev/README.md)). 콘솔까지 붙이는 순서는 [M4-06](../M4/06-gateway.md)에 있다.

```bash
./dev up
./dev seed
set -a; . ./.env.dev; set +a
./gradlew :platform:config-server:bootRun        # 터미널 1
./gradlew :platform:discovery-server:bootRun     # 터미널 2
./gradlew :platform:api-gateway:bootRun          # 터미널 3 (앞의 둘이 뜬 뒤)
./gradlew :services:catalog-service:bootRun      # 터미널 4

curl -s localhost:19600/api/categories
curl -s "localhost:19600/api/products?categoryId=C0001&q=usb&sort=PRICE_ASC&size=5"
curl -s localhost:19600/api/products/P0001
```

catalog-service가 Eureka에 올라 gateway가 알아보기까지 30초쯤 걸린다. 그동안은 503이다.

## 기록

### 6. 행위자와 감사 컬럼 (2026-12-13)

- 이미 만든 명령 넷(분류 생성 · 이름 변경 · 비활성화, 상품 등록)의 커맨드에 `actorId: UserId`를 실었다. 요청 본문에는 넣지 않는다. 두 Admin WebAdapter가 `@RequestHeader("X-User-Id")`를 `actorId()`(`shared/web/common`)로 `UserId`로 만들어 `toCommand(actorId)`에 넘긴다. 헤더가 없으면 프레임워크의 400(`BAD_REQUEST`), 틀린 값은 400 `INVALID_REQUEST`다.
- `UserId`가 `libs/contracts/vo`에 없어 먼저 만들었다 ([01](01-contracts-vo.md) 단계 1의 일부). 8-4-4-4-12 꼴의 16진수만 받고 대소문자는 가리지 않으며 값을 바꾸지 않는다. nil UUID도 받는다 (있던 행을 읽어야 한다).
- `CategoryModel` · `ProductModel`에 `createdBy` · `updatedAt` · `updatedBy`. `create`가 `updated_*`를 `created_*`와 같게 채우고, `rename` · `deactivate`가 시각과 행위자를 받아 `updated_*`를 바꾼다. 모델도 `updatedAt >= createdAt`을 지킨다.
- F001 §5.2의 "아무것도 바꾸지 않는 명령은 감사 컬럼도 바꾸지 않는다"를 이미 비활성인 분류의 비활성화와 **지금 이름과 같은 이름으로 바꾸기**에 적용했다. 둘 다 모델이 자기 자신을 돌려준다.
- `CategoryCommandPersistenceAdapter.update`가 `updated_at` · `updated_by`를 함께 쓴다. `created_*`는 쓰지 않는다.
- 상품 공개는 만들지 않았다. `ProductModel`에 공개 전이가 생기면 `published_at`과 `updated_at`을 같은 시각으로, `updated_by`를 행위자로 채운다.
- 확인: `./gradlew :libs:contracts:test :services:catalog-service:test` 통과(contracts 36개, catalog 191개). `:platform:api-gateway:test`와 다른 서비스 · 콘솔은 바뀐 것이 없어 돌리지 않았다.

### 6. 상품 공개와 `product.published` outbox (2026-12-13)

- `PublishProductCommand(productId, actorId)` → `ProductCommandHandler.publishProduct`. `write { }` 한 번 안에서 상품 `FOR UPDATE` → 분류 `FOR SHARE` → `ProductModel.publish`(순수 함수, 시각 · 행위자를 인자로) → 조건부 UPDATE(`WHERE status = 'DRAFT'`, `status` · `published_at` · `updated_at` · `updated_by`) → outbox 적재 순이다. `published_at`과 `updated_at`은 같은 `Clock` 시각이다.
- outbox는 application의 `ProductMessagePort`(`port/outbound/message`)와 그 어댑터 `ProductMessageAdapter`(`adapter/outbound/message`)를 거친다. 어댑터가 `EventEnvelope.forTopic` · `EventIds.productPublished` · `ProductPublishedV1`로 envelope을 만들어 `OutboxAppender`에 넘긴다. key는 `productId`, `occurredAt`은 공개 시각, `producer`는 `catalog-service`다. 페이로드에 감사 값은 없다. catalog에서 outbox를 쓰는 첫 명령이다.
- relay 설정은 더할 것이 없었다. `CommerceOutboxAutoConfiguration`이 `TransactionPort` · `KafkaOperations`가 있으면 켜지고, `commerce.outbox.*`는 공통 `config-repo/application.yml`에 있다.
- 오류: 없는 상품은 404 `PRODUCT_NOT_FOUND`, 비활성 분류는 422 `CATEGORY_INACTIVE`. 틀린 `productId` · `X-User-Id`는 400 `INVALID_REQUEST`.
- **F001에 없어서 정했고 F001에 반영한 것** (§6의 공개 행 · §8.1 · §5.2): 이미 공개된 상품의 공개는 200 `PUBLISHED`를 그대로 돌려주고 아무것도 바꾸지 않는다 (공개 시각 · 감사 컬럼 · outbox 모두). 분류를 다시 보지 않으므로 공개 뒤 분류가 비활성이 된 상품도 200이다. 근거는 §5.2의 "아무것도 바꾸지 않는 명령은 감사 컬럼도 바꾸지 않는다", 분류 비활성화의 "이미 비활성이면 그대로 200", §8.1의 "공개된 뒤의 비활성화는 상품에 영향이 없다", `eventId`가 상품마다 하나(`product-published:<productId>`)라는 점이다. 409로 거절하려면 새 오류 코드가 필요해 고르지 않았다. 사용자가 이 동작을 그대로 받아들였다.
- 확인: `./gradlew :services:catalog-service:spotlessApply :services:catalog-service:test` 통과(212개, 전에는 191개). `libs/**`는 고치지 않아 `:libs:contracts:test` · `:libs:shared:test`는 돌리지 않았고, `:platform:api-gateway:test` · 다른 서비스 · 콘솔도 돌리지 않았다. 띄워서 Kafka까지 나가는지는 보지 않았다 (relay는 `libs/shared`의 테스트가 본다).

### 7. catalog 관리자 조회 (2026-12-13)

- `GET /api/admin/categories` → `CategoryAdminQueryWebAdapter` → `GetAdminCategoryTreeUseCase`(`CategoryQueryHandler`). `GET /api/admin/products?status=&size=&cursor=` → `ProductAdminQueryWebAdapter` → `ListAdminProductsUseCase`(`ProductQueryHandler`). 둘 다 `query { }`로 읽고 `X-User-Id`를 받지 않는다.
- 분류 나무는 공개 나무와 같은 칸에 `status`(`ACTIVE` · `INACTIVE`)가 더해진다. 형제 순서는 공개 나무와 같다 (`created_at` 오름차순, 동률이면 `category_id` 오름차순). 결과는 `AdminCategoryNodeResult`, 포트는 `CategoryQueryPersistencePort.findAll()`이다.
- 상품 목록은 `created_at` 내림차순 · 동률이면 `product_id` 내림차순의 keyset이다. 커서는 `AdminProductCursor(createdAt, productId)`이고 `AdminProductCursorCodec`이 `CREATED|<등록 시각>|<상품 ID>`를 base64url로 싣는다. `size + 1`행을 읽어 한 행이 남으면 `nextCursor`를 준다. 조건은 `AdminProductListCondition(status, cursor, limit)`, 포트는 `ProductQueryPersistencePort.findAll(condition)`이다. `size`(1~50, 기본 20)는 공개 목록의 `PageSize`를 그대로 쓴다.
- 틀린 `status`(모르는 값 · 소문자 · 빈 값) · `size` · 풀 수 없는 `cursor`는 400 `INVALID_REQUEST`다. 공개 목록의 커서는 머리말이 달라 풀 수 없는 커서다.
- `infra/db/catalog/V8__product_admin_list_index.sql`: `idx_product_created_latest` = `product (created_at DESC, product_id DESC)`. 부분 인덱스가 아니다. **운영 DB에는 아직 적용하지 않았다** (V7까지 적용돼 있다).
- **F001에 없어서 정했고 F001에 반영한 것** (§5.2 "관리자의 상품 목록" · §6 "`catalog` 관리자 조회의 응답"). 사용자가 이 동작을 그대로 받아들였다:
  - 관리자 상품 목록의 행은 공개 목록의 행(`productId` · `categoryId` · `name` · `price` · `imageUrl` · `publishedAt`)에 `status`를 더한 것이다. `publishedAt`은 `DRAFT`이면 `null`이다. 설명은 싣지 않는다 (공개 목록과 같다). 정렬 값인 `created_at`은 감사 값이라 싣지 않았다 (ADR-0016).
  - 관리자 분류 나무의 분류에는 `status`만 더했다. 비활성 시각 · 감사 값은 싣지 않는다.
  - 커서는 `status`를 담지 않는다. 다른 `status`로 받은 커서를 보내도 400이 아니고, 그 자리 뒤의 행을 새 `status`로 걸러 준다. 순서가 `status`와 무관해 커서의 뜻이 달라지지 않기 때문이다 (공개 목록의 `sort`는 순서를 바꾸므로 커서에 담는다).
  - 받지 않는 쿼리(`categoryId` · `q` · `sort`)가 와도 오류가 아니고 무시한다.
- gateway는 고치지 않았다 (단계 10). 읽어 본 결과: `config-repo/api-gateway.yml`의 catalog 라우트가 `/api/admin/products/**`를 넘기므로 `GET /api/admin/products`는 지금도 catalog로 간다. `/api/admin/categories/**`는 어느 라우트에도 없어 `GET /api/admin/categories`는 gateway에서 404다 (같은 경로의 명령 셋도 마찬가지). `SecurityConfig`는 `/api/admin/**`에 `SCOPE_ADMIN`을 요구하므로 인증 쪽은 더할 것이 없다.
- 확인: `./gradlew spotlessApply` 뒤 `./gradlew :services:catalog-service:test` 통과(235개, 전에는 212개). 쿼리 · 순서 · 페이지는 진짜 PostgreSQL에서 봤다 (`CatalogAdminQueryHandlerTest`: 비활성 분류와 상태, `DRAFT` 포함, `status` 거르기, 등록 시각 · 상품 번호 순서, 여러 `size`로 끝까지 읽어 겹침 · 빠짐 없음, 페이지 사이의 공개 · 등록). `libs/**`는 고치지 않아 `:libs:*:test`는 돌리지 않았고, `:platform:api-gateway:test` · 다른 서비스 · 콘솔도 돌리지 않았다. 띄워서 gateway를 거치는 호출과 인덱스를 실제로 타는지(`EXPLAIN`)는 보지 않았다.

### 8. 길이 규칙의 DB CHECK (2026-12-14)

- `infra/db/catalog/V9__name_description_length.sql`이 제약 셋을 더한다: `chk_category_name_length`(`char_length(name) <= 30`), `chk_product_name_length`(`char_length(name) <= 100`), `chk_product_description_length`(`char_length(description) <= 1000`). 하한은 넣지 않았다. 이름 1자 이상은 있던 `chk_category_name` · `chk_product_name`이 지키고 설명은 0자가 된다.
- 글자 수는 `char_length`(코드 포인트)다. 앱의 값 타입(`CategoryName` · `ProductName` · `ProductDescription`)은 `value.length`(UTF-16 단위)로 세므로 앱이 DB보다 엄격하거나 같다. 앱을 통과한 값이 DB에서 막히는 일은 없다.
- `product.name`의 CHECK는 닿지 않는다. 컬럼이 `VARCHAR(100)`이라 101자는 CHECK 전에 타입의 길이에서 막히고 제약 이름이 없다. 컬럼은 넓히지 않았고 `ProductTable`도 그대로다. `category.name`은 `VARCHAR(50)`이라 31~50자가 `chk_category_name_length`로 막히고, 51자부터는 타입이 먼저 막는다.
- 행이 있어도 적용되고, 상한을 넘는 행이 있으면 실패한다. `infra/seed/catalog.json`의 가장 긴 값은 분류 이름 12자 · 상품 이름 28자 · 설명 136자라 걸리지 않는다.
- 테스트: `CategoryTableTest`(30자는 받고 31 · 50자는 `chk_category_name_length`), `ProductTableTest`(이름 100자는 받고 101자는 예외, 설명 0 · 1,000자는 받고 1,001자는 `chk_product_description_length`), `LengthChecksMigrationTest`(V1~V8 → 경계 길이의 행 → V9가 적용되고 값이 그대로, 31자 분류 이름 · 1,001자 설명이 있으면 V9가 실패).
- 프로덕션 Kotlin(`src/main`)은 고치지 않았다.
- 확인: `./gradlew :services:catalog-service:spotlessApply :services:catalog-service:test` 통과(259개, 전에는 250개). `libs/**` · `:platform:api-gateway:test` · 다른 서비스 · 콘솔은 바뀐 것이 없어 돌리지 않았다. **로컬 dev DB와 운영(홈서버) DB에는 V9를 적용하지 않았다.** 운영은 V8까지다.

### 9. 재고 행 만들기의 틀 (2026-12-14)

`product.published`를 받아 재고 행을 만드는 흐름에서 핸들러를 뺀 나머지를 만들었다. 단계 9는 끝나지 않았다.

- 만든 것
  - `libs/contracts/vo/Quantity`: `Long` 개, `>= 0`(0은 된다), `ZERO`, 덧셈(`Math.addExact`), 비교. 뺄셈은 넣지 않았다 ([01](01-contracts-vo.md) 단계 1의 일부).
  - `StockItemModel(productId, availableQuantity, reservedQuantity)`과 `create(productId)`(가용 · 예약 모두 0). `stock_item`에 시각 · 감사 컬럼이 없어 `Clock`을 받지 않는다. 입고 같은 다른 전이는 없다.
  - `CreateStockItemCommand(eventId, productId)`, `CreateStockItemUseCase.createStockItem`, `StockItemCommandPersistencePort.insertIfAbsent(model): Boolean`.
  - `StockItemTable.toModel` / `assign`, `StockItemCommandPersistenceAdapter`. `insertIfAbsent`는 `ON CONFLICT DO NOTHING`이고 넣었으면 `true`다. 이미 있는 행의 수량을 바꾸지 않는다 (upsert가 아니다, F001 §9-1).
  - `ProductPublishedMessageListener`(`inbound/message`): envelope의 `eventId`와 `payload.productId`만 커맨드에 싣고, 처리가 끝난 뒤 ack한다. 값 없음 · 읽기 실패 · 다른 `eventType`/`schemaVersion` · 빈 `eventId`는 `ContractViolationException`이다. 읽기 실패를 감싸는 코드는 display에 이어 두 번째 쓰임이라 `libs/shared`로 올리지 않고 서비스 안에 두었다.
  - 배선은 더한 것이 없다. `ProcessedEventPersistencePort` · `TransactionPort`는 `CommercePersistenceAutoConfiguration`이 주고, 컨슈머 그룹은 `config-repo/inventory-service.yml`에 이미 있다.
- 남은 것
  - `StockItemCommandHandler`(`application/handler`, `CreateStockItemUseCase` 구현)는 사용자가 친다. `consumer` 이름은 `inventory-service.product-published`다 (F001 §7).
  - **핸들러가 없어 `CreateStockItemUseCase` 빈이 없으므로 지금은 `inventory-service`가 뜨지 않는다** (리스너가 주입받지 못한다). 핸들러가 들어올 때까지 배포하지 않는다.
  - 핸들러 테스트(진짜 PostgreSQL: 재고 행과 멱등 기록이 같은 트랜잭션, 같은 이벤트의 재처리, 이미 있는 행의 수량 유지).
  - 입고, 재고 조회.
- 테스트: `QuantityTest`, `StockItemModelTest`, `StockItemTableTest`(`toModel` · `assign` 왕복), `StockItemPersistencePortAdaptersTest`(없으면 넣고 `true`, 가용 7 · 예약 3인 행이 있으면 `false`이고 수량 그대로, 다른 상품의 행은 그대로), `ProductPublishedMessageListenerTest`(UseCase는 손으로 쓴 가짜).
- 확인: `./gradlew :libs:contracts:spotlessApply :libs:contracts:test :services:inventory-service:spotlessApply :services:inventory-service:test` 통과(contracts 42개, 전에는 36개. inventory 67개, `InventoryArchitectureTest` 포함). `Quantity`는 새 파일이라 `libs/contracts`에 의존하는 다른 모듈(`libs/shared` · 다른 서비스 · gateway)과 콘솔은 돌리지 않았다. 스프링 컨텍스트를 띄우는 테스트는 없고, 띄워서 Kafka 레코드를 받는지 · 계약 위반이 DLT로 가는지는 보지 않았다.

### 9. 재고 행 만들기의 핸들러 (2026-12-18)

위 "남은 것" 가운데 핸들러와 그 테스트가 들어왔다. 단계 9는 끝나지 않았다. 입고와 재고 조회가 남았다.

- `StockItemCommandHandler`(`application/handler`, `CreateStockItemUseCase` 구현). `write { }` 한 번 안에서 `processed_event`(`inventory-service.product-published`, `eventId`)를 먼저 남기고, 처음 보는 이벤트일 때만 `StockItemModel.create(productId)`를 `insertIfAbsent`로 넣는다. 재처리는 아무것도 하지 않고 끝난다. `Clock`은 받지 않는다.
- 멱등 기록은 새로 남았는데 재고 행이 이미 있으면 오류가 아니다. 수량을 그대로 두고 멱등 기록만 남긴다 (F001 §9-1에서 끌어낸 동작이다).
- `CreateStockItemUseCase` 빈이 생겨 리스너가 주입받는다. "핸들러가 들어올 때까지 배포하지 않는다"는 풀렸다. 다만 띄워서 확인하지는 않았다.
- 테스트: `StockItemCommandHandlerTest` 6개(진짜 PostgreSQL). 처음 받은 이벤트의 재고 행(0 · 0)과 멱등 기록, 같은 이벤트의 재처리, 수량이 바뀐 뒤의 재처리가 수량을 되돌리지 않는 것, 이미 있는 행의 수량 유지, 상품마다 따로, 재고 행을 쓰지 못하면 멱등 기록도 남지 않고 다시 받으면 생기는 것(같은 트랜잭션). 마지막만 실패를 일으키는 손으로 쓴 가짜 포트를 쓴다.
- 확인: `./gradlew :services:inventory-service:spotlessApply :services:inventory-service:test` 통과(73개, 전에는 67개. `InventoryArchitectureTest` 포함). `libs/**` · 다른 서비스 · gateway · 콘솔은 바뀐 것이 없어 돌리지 않았다. 스프링 컨텍스트를 띄워 빈이 주입되는지, Kafka 레코드로 재고 행이 생기는지는 보지 않았다.

### 9. 입고의 도메인 (2026-12-18)

입고에서 설계가 이미 정해진 도메인 부분만 만들었다. 단계 9는 끝나지 않았다.

- `InventoryErrorCode`: `INVALID_REQUEST` · `PRODUCT_NOT_FOUND` · `IDEMPOTENCY_KEY_REUSED` (F001 §6 오류 표).
- `domain/stockitem/exception`: `ProductNotFoundException`(404, 재고 행이 없는 상품) · `IdempotencyKeyReusedException`(422). 아직 던지는 곳이 없다.
- `StockItemModel.receive(quantity)`: 가용 수량에 더한 새 모델을 준다. 예약 수량은 그대로다. 수량 0은 `IllegalArgumentException`이다 (`stock_event`의 `RECEIVE`는 `available_delta > 0`). `Long`을 넘으면 `Quantity`의 덧셈이 `ArithmeticException`을 던진다.
- 남은 것. application · web 계층은 아래 셋이 F001에 정해진 뒤에 한다.
  - 입고와 재고 조회 둘의 요청 · 응답 본문의 칸 (F001 §6에 "`inventory`의 요청과 응답"이 없다. 표에는 "200 수량"뿐이다).
  - 입고 수량의 상한 (F001 §2 · §5.3).
  - 멱등 키의 값 규칙과 값 타입의 자리 (F001 §3 표에 없다. `stock_event.ref_id`는 `VARCHAR(64)`다).
- 위 셋을 F001에 정했다 (2026-12-18): §2 · §3 · §5.3 · §6 "`inventory`의 요청과 응답". 입고 수량은 1~1,000,000(`ReceiptQuantity`, `inventory`의 `domain/stockitem/vo`), 멱등 키는 `^[A-Za-z0-9_-]{1,64}$`(`IdempotencyKey`, `libs/contracts/vo`), 본문은 `quantity`, 응답은 `productId` · `availableQuantity` · `reservedQuantity`다. 두 값 타입과 application · web 계층은 아직 없다. 콘솔의 `StockRules.receiptQuantity`에는 상한이 없다.
- 입고 수량의 값 타입 `ReceiptQuantity`를 두지 않기로 했다 (2026-12-21, 사용자 결정). 입고 수량의 상한(1,000,000)도 두지 않는다. 입고 수량은 `Quantity`이고 `StockItemModel.receive`가 1 이상인지만 본다 (지금 코드 그대로다). F001 §2 · §3 · §5.3 · §6을 고쳤다. `IdempotencyKey`(`libs/contracts/vo`)는 들어왔고 테스트는 아직 없다.
- 테스트: `StockItemModelTest`에 입고 6개(`kotest-property`로 총량이 입고 수량만큼만 느는 것 포함), `StockItemExceptionsTest` 2개.
- 확인: `./gradlew :services:inventory-service:spotlessApply :services:inventory-service:test` 통과(81개, 전에는 73개). `libs/**` · 다른 서비스 · gateway · 콘솔은 바뀐 것이 없어 돌리지 않았다.

### 10. gateway의 `/api/admin/categories/**` 라우트 (2026-12-13)

- `config-repo/api-gateway.yml`의 catalog 라우트 `Path`에 `/api/admin/categories/**`를 더했다. 분류의 관리자 명령 셋과 `GET /api/admin/categories`가 gateway에서 404였다. `SecurityConfig`는 고치지 않았다 (`/api/admin/**`은 이미 `SCOPE_ADMIN`).
- `CatalogAdminRouteTest`(gateway 모듈)가 **진짜 `config-repo/api-gateway.yml`** 을 `spring.config.import`로 읽어 라우트를 본다. `lb://catalog-service`는 simple discovery client에 가짜 catalog 하나를 올려 받는다 (Eureka는 끈 채로). 다른 서비스는 인스턴스가 없다. `build.gradle.kts`가 그 yml을 `test`의 입력으로 올려, yml만 고쳐도 테스트가 다시 돈다.
  - 관리자 토큰(`scope = "USER ADMIN"`): `GET` · `POST /api/admin/categories`, `PATCH /api/admin/categories/{id}`, `POST …/deactivate`, `GET /api/admin/products?status=&size=`, `POST /api/admin/products`, `POST …/publish`가 메서드 · 경로 · 쿼리 그대로 catalog에 닿는다.
  - 넘어간 요청에서 클라이언트가 보낸 `X-User-Id` · `X-User-Role`은 지워지고 `X-User-Id`는 토큰의 `sub`다 (catalog의 관리자 명령이 행위자로 쓴다, ADR-0016).
  - 회원 토큰(`scope = "USER"`)은 403, 토큰이 없으면 401이고 catalog에 닿지 않는다.
  - `/api/admin/inventory/**`(인스턴스 없음, 503) · 모르는 관리자 경로(404)는 catalog로 가지 않는다.
  - 라우트 줄을 빼고 돌리면 이 테스트가 404로 실패하는 것을 봤다.
- 토큰 · 가짜 하위 서버를 `support/GatewayTestFixtures.kt`로 꺼내 `UserIdentityHeaderFilterTest`와 함께 쓴다. 그 테스트의 내용은 그대로다.
- [M1 계획](../M1-core-loop.md) "03의 gateway · 경로 할 일"의 네 줄 가운데 셋이 끝났다: `GET /api/categories`의 `permitAll`(단계 5), 라우트의 `/api/categories/**`(단계 5) · `/api/admin/categories/**`(이 단계), `CategoryAdminCommandWebAdapter`의 경로(단계 6). 남은 하나는 첫 리스너의 envelope 역직렬화 실패 → DLT이고 단계 9(inventory)의 일이다. `ContractViolationException`은 `libs/shared`에 있지만 아직 쓰는 곳이 없다.
- 같은 계획의 다른 gateway 줄: `/api/admin/products/**`가 `GET`도 넘기는 것은 이 테스트가 본다. `/api/admin/shipments/**`의 `GET`(07), `GET /api/admin/inventory`(경로 끝에 ID가 없는 꼴, 단계 9), multipart `POST`를 메모리에 올리지 않고 넘기는지(상품 이미지 올리기)는 보지 않았다.
- 확인: `./gradlew :platform:api-gateway:spotlessApply :platform:api-gateway:test` 통과(13개, 전에는 8개). `config-server`에는 테스트가 없다. catalog · 다른 서비스 · `libs/**` · 콘솔은 고치지 않아 돌리지 않았다. 띄워서 진짜 Eureka · catalog를 거치는 호출은 보지 않았다. 운영에는 아무것도 하지 않았다 (반영하려면 `config-server` 빌드 + `api-gateway` 재기동).
