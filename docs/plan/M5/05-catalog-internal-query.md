# M5-05. catalog의 내부 조회

> 근거: [F002 §5.5 · §6 "서비스 내부 조회"](../../design/F002-display-main.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md) · [M5 "05의 catalog 할 일"](../M5-display.md). 선행: 없다 (`catalog`만 바뀐다).
> 끝나면: `GET /internal/products?size=&cursor=`가 공개된 상품을 공개 순으로 페이지마다 준다. `display`의 사본 채우기([06](06-product-copy.md))가 이것을 읽는다.

## 단계

- [x] 1. 커서: `PublishedProductCursor`(`published_at`, `product_id`)와 `PublishedProductCursorCodec`. 공개 목록의 커서(`ProductCursor`)와 종류가 달라 서로 받지 않는다
- [x] 2. 조회: `ListInternalProductsUseCase` · `ListInternalProductsQuery` · `InternalProductPageResult`. `ProductQueryHandler`가 `read { }`(primary)로 `size + 1`행을 읽는다
- [x] 3. 쿼리: `ProductQueryPersistencePort.findPublishedInOrder`. `PUBLISHED`만, `published_at` 오름차순 · `product_id` 오름차순, keyset. 표 · 인덱스 · 마이그레이션은 바뀌지 않는다
- [x] 4. `ProductInternalQueryWebAdapter`(`/internal/products`): 행에 `productId` · `categoryId` · `name` · `price` · `imageUrl` · `publishedAt`. 틀린 `size` · 풀 수 없는 `cursor`는 400 `INVALID_REQUEST`
- [x] 5. 테스트: 커서 코덱, 쿼리(진짜 PostgreSQL: 순서 · 페이지 이어 붙이기 · 훑는 동안 공개된 상품), 핸들러(`read` 블록 · `size + 1`), WebAdapter. `CatalogArchitectureTest`가 이름 · 경로 · query UseCase 의존을 본다

## 하지 않은 것

- gateway 라우트에 `/internal/**`를 더하지 않았다. `catalog`에 `display`에 맞춘 설정 · 이벤트는 없다.

## 확인 기준

- `./gradlew :services:catalog-service:test`가 통과한다.
