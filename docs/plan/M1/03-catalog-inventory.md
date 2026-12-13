# M1-03. catalog · inventory: 분류 · 상품 · 재고

> 근거: [F001 §2 · §3 · §5.2 · §5.3 · §6 · §7](../../design/F001-core-commerce-loop.md) · [ADR-0006](../../adr/0006-api-version-by-header.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md) · [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md). 선행: 00 · 01 · 02.
> 끝나면: 관리자가 분류를 만들고 상품을 등록 · 공개하고 입고한다. 누구나 분류 나무를 보고 상품을 찾는다. `inventory`가 `product.published`를 받아 재고 행을 만든다.

## 단계

- [x] 1. F001 §6: 응답 본문의 틀(`data` · `error`)과 `catalog` 공개 조회 셋의 응답 모양
- [x] 2. 값 타입: `libs/contracts/vo`의 `ProductId` · `CategoryId` · `ImageUrl` · `Money`(01의 단계 1 · 6 · 7 가운데 조회가 쓰는 넷), `catalog`의 `CategoryName`(1~30자) · `ProductName`(1~100자) · `ProductDescription`(0~1,000자) + 단위 테스트
- [x] 3. `infra/db/catalog/V6`: `product.image_url`, 상품 찾기의 부분 인덱스 둘(`idx_product_published_latest` · `idx_product_published_price`). `ProductTable`의 `imageUrl`, 왕복 테스트
- [x] 4. catalog 공개 조회: `GET /api/categories`(`CategoryQueryWebAdapter`), `GET /api/products` · `GET /api/products/{productId}`(`ProductQueryWebAdapter`). `query { }`로 읽는다
- [x] 5. gateway: `GET /api/categories`를 토큰 없이 통과시키고 catalog 라우트에 `/api/categories/**`를 더한다
- [ ] 6. catalog 명령: 분류 생성 · 이름 변경 · 비활성화, 상품 등록 · 공개, `product.published` outbox (`CategoryAdminCommandWebAdapter` · `ProductAdminCommandWebAdapter`)
  - [x] 분류 생성 `POST /api/admin/categories` (`CreateCategoryUseCase` · `CategoryCommandHandler` · `CategoryCommandPersistencePort`). 나머지 명령이 따라 쓸 본보기다
  - [x] 분류 이름 변경 `PATCH /api/admin/categories/{categoryId}` · 비활성화 `POST /api/admin/categories/{categoryId}/deactivate` (`RenameCategoryUseCase` · `DeactivateCategoryUseCase`). 예외는 애그리거트별 `domain/<aggregate>/exception`, `InvalidRequestException`은 `shared/web/common`으로 옮겼다
  - [x] 상품 등록 `POST /api/admin/products` (`CreateProductUseCase` · `ProductCommandHandler` · `ProductCommandPersistencePort`). persistence 포트는 애그리거트마다 한 파일(`<Agg>PersistencePorts.kt`)에 command · query 인터페이스를 함께 둔다
  - [x] 행위자와 감사 컬럼 (F001 §5 "감사 컬럼" · §6, [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md)). 상품 공개보다 먼저 한다. 공개도 `product`를 고치므로 처음부터 행위자를 싣고 만든다. 선행: [00](00-persistence-tables.md) 단계 9의 catalog 마이그레이션
    - `CategoryAdminCommandWebAdapter` · `ProductAdminCommandWebAdapter`가 `X-User-Id`를 `UserId`로 읽어 커맨드의 `actorId`에 넣는다. 틀린 값은 400 `INVALID_REQUEST`
    - `CategoryModel` · `ProductModel`에 `createdBy` · `updatedAt` · `updatedBy`. 만들 때 `updated_*`를 `created_*`와 같게, 이름 변경 · 비활성화는 `updated_*`를 그 명령의 `Clock` 시각 · 행위자로
    - `toModel` / `assign`, 이미 만든 명령 넷(분류 생성 · 이름 변경 · 비활성화, 상품 등록)의 커맨드 · 핸들러 · 테스트
    - 이미 비활성인 분류의 비활성화는 감사 컬럼을 바꾸지 않는다
  - [ ] 상품 공개, `product.published` outbox. `published_at`과 `updated_at`은 같은 시각이고 `updated_by`는 행위자다. 페이로드에는 감사 값을 싣지 않는다
- [ ] 7. catalog 관리자 조회: `GET /api/admin/categories`, `GET /api/admin/products`. 관리자 목록의 인덱스 `product (created_at DESC, product_id DESC)`
- [ ] 8. 길이 규칙의 DB CHECK: `category.name` 30자 · `product.name` 100자 · `product.description` 1,000자 (`char_length`, 새 마이그레이션. V6은 대표 이미지 · 상품 찾기 인덱스가 썼다)
- [ ] 9. inventory: 재고 행 만들기(`product.published` 소비), 입고, 재고 조회
- [ ] 10. gateway: `/api/admin/categories/**` 라우트, 관리자 목록의 `GET` 확인 ([M1 계획](../M1-core-loop.md) "03의 gateway · 경로 할 일")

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
