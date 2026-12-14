# M1-01. 계약: 공유 값 타입 · 페이로드 · eventId

> 근거: [F001 §3 · §7](../../design/F001-core-commerce-loop.md). 선행: M0.
> 끝나면: 어느 서비스든 페이로드 타입을 import해 outbox에 적고, 소비자가 `ContractJson.readEnvelope<…>()`로 읽는다.

## 단계

- [ ] 1. `libs/contracts/vo`: `UserId` · `ProductId` · `OrderId` · `PaymentId` · `ShipmentId` · `Money` · `Quantity` · `OrderLineItem` + 단위 테스트 (F001 §3 표의 검증 그대로. `UserId`도 UUID 형식이다)
  - [x] `UserId`(`UserIdTest`) · `ProductId` · `Money`(`CatalogValueTest`)
  - [x] `Quantity`(`QuantityTest`). `>= 0`, `ZERO`, 덧셈(넘치면 실패), 비교. 뺄셈과 `Money × Quantity`는 아직 없다 (재고 예약 · 금액 계산 단계에서 넣는다)
  - [ ] `OrderId` · `PaymentId` · `ShipmentId` · `OrderLineItem`. 배송지의 `RecipientName` · `RecipientPhone` · `Address`도 아직 없다 ([M1 계획](../M1-core-loop.md) "주문 찾기 · 모자란 상품 · 배송지 규칙 · 관리자 목록의 백엔드 할 일")
- [ ] 2. enum: `ReservationRejectReason` · `PaymentDeclineReason` · `CancelReason`
- [ ] 3. `EventIds`: F001 §7의 `eventId` 규칙 11개. 접두사는 여기 한 곳. 64자 이하 테스트
  - [x] `productPublished`
- [ ] 4. 페이로드 `<Event>V1` 11개 (`message/`). 생성 때 검증(수량 `> 0`, 줄 1~20개 …). 필드는 F001 §7 토픽 표 그대로다: `order.confirmed`에 접수 시각 `placedAt`이 있고, `reservation.rejected`의 `shortages[]`는 F001 §8.2의 표대로 담는다 (담는 일은 `inventory`가 한다)
  - [x] `ProductPublishedV1` (검증: `name`이 비어 있지 않다, `price > 0`)
- [ ] 5. 스냅샷 테스트: 페이로드마다 envelope JSON을 `src/test/resources/snapshots/<topic>.json`과 비교 (trading-server의 `ContractSnapshotTest`와 같은 형태)
  - [x] `commerce.catalog.product.published.v1`
- [x] 6. 대표 이미지 (F001 §3 · §7): `ImageUrl` VO + 단위 테스트, `ProductPublishedV1.imageUrl`(nullable), 스냅샷. `imageUrl`이 없는 JSON을 `null`로 읽는 테스트
- [x] 7. 분류 (F001 §3 · §7, [F002 §7](../../design/F002-display-main.md)): `CategoryId` VO(`^C[0-9]{4,9}$`) + 단위 테스트, `ProductPublishedV1.categoryId`(nullable), 스냅샷. `categoryId`가 없는 JSON을 `null`로 읽는 테스트

## 확인 기준

- `./gradlew :libs:contracts:test` 통과.
- 모든 토픽에 페이로드와 스냅샷이 하나씩 있다.
