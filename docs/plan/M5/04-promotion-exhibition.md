# M5-04. 행사 · 기획전

> 근거: [F002 §2.1 · §3 · §5.2 · §6](../../design/F002-display-main.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md) · [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md). 선행: [03](03-tables.md).
> 끝나면: 관리자 API로 행사 · 기획전을 만들고 공개 · 종료하며, 공개 조회가 노출 중인 것만 F002 §5.2의 순서로 준다.

## 단계

- [x] 1. 값 타입: `PromotionId` · `PromotionTitle` · `ExhibitionId` · `ExhibitionTitle` · `ExhibitionDescription` · `ExhibitionProducts`(1~20개, 겹치지 않음) · `LinkUrl` · `DisplayOrder` · `DisplayPeriod` · `PageSize` · `AdminDisplayCursor`
- [x] 2. 모델과 상태 전이: `PromotionModel` · `ExhibitionModel`의 `create` · `publish` · `end`. 초안이 아니면 공개하지 못하고, 끝 시각이 지난 것도 공개하지 못한다. 이미 종료된 것을 종료하면 그대로다
- [x] 3. 노출 판정 `DisplayVisibility.isVisible(status, period, now)`: 순수 함수. `PUBLISHED`이고 `startsAt <= now < endsAt`. "지금"은 핸들러가 `Clock`에서 받는다
- [x] 4. `DisplayErrorCode`와 예외: 404 `PROMOTION_NOT_FOUND` · `EXHIBITION_NOT_FOUND`, 409 `INVALID_PROMOTION_STATE` · `INVALID_EXHIBITION_STATE`, 422 `DISPLAY_PERIOD_ENDED` · `PRODUCT_NOT_DISPLAYABLE`, 400 `INVALID_REQUEST`
- [x] 5. 포트 · 핸들러: 명령(`write { }`, 공개 · 종료는 행을 잠그고 `status = 이전 상태` 조건으로 바꾼다), 조회(`query { }`). 기획전 생성은 같은 `write` 안에서 사본을 확인한다
- [x] 6. 영속 어댑터: 표의 `toModel` · `assign`, 노출 중 조회(자리별 상한, `display_order` · `starts_at DESC` · ID), 관리자 목록(keyset, `created_at DESC` · ID `DESC`), 상품 사본 조회(`findByIds`)
- [x] 7. WebAdapter 여섯: `PromotionQueryWebAdapter` · `PromotionAdminCommandWebAdapter` · `PromotionAdminQueryWebAdapter` · `ExhibitionQueryWebAdapter` · `ExhibitionAdminCommandWebAdapter` · `ExhibitionAdminQueryWebAdapter` (F002 §6)
- [x] 8. 테스트: 모델 · 값 · 노출 판정(경계와 속성), 핸들러(진짜 PostgreSQL), WebAdapter(본문 · 상태 코드 · 오류 코드)

## F002에 없어서 정한 것

아래는 F002 §6 "응답의 모양"에 옮겨 적었다. 관리자 응답의 `createdAt`만 옮기지 않았다 ([M5 "알려진 남은 일"](../M5-display.md)).

- **응답의 기간은 `startsAt` · `endsAt` 두 필드다.** 시각은 ISO-8601 UTC 문자열이다.
- **공개 조회의 상품 행은 `productId` · `name` · `price` · `imageUrl` · `categoryId`다.** 사본의 값이다 (F002 §5.5).
- **관리자의 생성 · 공개 · 종료 응답은 관리자 목록의 행과 같은 모양이다.** `promotionId`(`exhibitionId`) · `status`에 더해 `visible` · 기간 · `displayOrder` · `createdAt` · `publishedAt` · `endedAt`을 준다. 기획전은 `productCount`를 주고, 상품 배열은 생성 응답과 관리자 상세에서만 채운다.
- **관리자 목록의 커서는 목록마다 다르다.** 행사 목록의 커서를 기획전 목록에 넣으면 400 `INVALID_REQUEST`다.
- **ID는 어댑터가 만든 UUID다.** 순번이 아니므로 관리자 목록의 동률은 ID의 문자열 순서로 가른다.
- **목록의 기획전에서 사본이 없는 상품은 건너뛴다.** 생성 때 사본을 확인하고 사본을 지우지 않으므로 생기지 않는 경우이고, 조회가 그 때문에 실패하지 않게 한다.

## 이 단계에서 되지 않는 것

- 기획전을 만들려면 `product_copy`에 그 상품이 있어야 한다. 사본을 채우는 리스너와 작업은 [06](06-product-copy.md)이라, 그 전에는 테스트가 사본을 직접 넣는다.

## 확인 기준

- `./gradlew :services:display-service:test`가 통과한다.
