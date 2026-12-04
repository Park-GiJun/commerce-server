# M1-01. 계약: 공유 값 타입 · 페이로드 · eventId

> 근거: [F001 §3 · §7](../../design/F001-core-commerce-loop.md). 선행: M0.
> 끝나면: 어느 서비스든 페이로드 타입을 import해 outbox에 적고, 소비자가 `ContractJson.readEnvelope<…>()`로 읽는다.

## 단계

- [ ] 1. `libs/contracts/vo`: `UserId` · `ProductId` · `OrderId` · `PaymentId` · `ShipmentId` · `Money` · `Quantity` · `OrderLineItem` + 단위 테스트 (F001 §3 표의 검증 그대로)
- [ ] 2. enum: `ReservationRejectReason` · `PaymentDeclineReason` · `CancelReason`
- [ ] 3. `EventIds`: F001 §7의 `eventId` 규칙 11개. 접두사는 여기 한 곳. 64자 이하 테스트
- [ ] 4. 페이로드 `<Event>V1` 11개 (`message/`). 생성 때 검증(수량 `> 0`, 줄 1~20개 …)
- [ ] 5. 스냅샷 테스트: 페이로드마다 envelope JSON을 `src/test/resources/snapshots/<topic>.json`과 비교 (trading-server의 `ContractSnapshotTest`와 같은 형태)

## 확인 기준

- `./gradlew :libs:contracts:test` 통과.
- 모든 토픽에 페이로드와 스냅샷이 하나씩 있다.
