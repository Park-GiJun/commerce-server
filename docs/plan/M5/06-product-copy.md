# M5-06. 상품 사본

> 근거: [F002 §5.5 · §6 "서비스 내부 조회" · §7](../../design/F002-display-main.md) · [ADR-0012](../../adr/0012-display-service.md). 선행: [03](03-tables.md) · [04](04-promotion-exhibition.md) · [05](05-catalog-internal-query.md).
> 끝나면: `product_copy`가 `product.published` 이벤트와 사본 채우기 두 길로 찬다. 기획전에 넣을 상품이 `display`에 있다.

## 단계

- [x] 1. 리스너 `ProductPublishedMessageListener`: 일반 함수 + `runBlocking(MDCContext())`, 처리가 끝난 뒤 ack. 읽을 수 없는 레코드 · 다른 `eventType`은 `ContractViolationException`(DLT). 없는 `categoryId` · `imageUrl`은 `null`
- [x] 2. `ApplyProductPublishedUseCase`: 한 `write`에서 `processed_event`(`display-service.product-published`)를 적고 `product_copy`를 upsert한다. 같은 이벤트가 다시 오면 아무것도 바꾸지 않는다
- [x] 3. 조회 클라이언트: `CatalogProductClientPort`(`port/outbound/client`), `@HttpExchange`(`suspend`) `CatalogProductHttpClient`, 로드밸런스 `WebClient`(`http://catalog-service`), 연결 · 응답 timeout은 `commerce.display.catalog-client-timeout`
- [x] 4. `BackfillProductCopiesUseCase`: 한 페이지. 트랜잭션 밖에서 조회하고, 한 `write`에서 없는 행만 넣고(`ON CONFLICT DO NOTHING`) `next_cursor`를 바꾼다. 처음이면 기록을 만들고, 마지막 페이지면 `completed_at`을 적는다. 끝난 기록이면 `catalog`를 부르지 않는다
- [x] 5. 러너 `ProductCopyBackfillRunner`(`SmartLifecycle`): 기동 때 백그라운드에서 끝날 때까지 페이지를 잇는다. 실패하면 `copy-backfill-retry-interval` 뒤 같은 커서로 다시 한다. 횟수 상한은 없다
- [x] 6. 지표: `commerce.display.copy.backfill.completed`(끝났으면 1) · `commerce.display.copy.backfill.failures`
- [x] 7. 테스트: 핸들러(진짜 PostgreSQL: 멱등 · upsert · 페이지 · 재시도 · 덮어쓰지 않음), 리스너(ack · 계약 위반), 러너, 클라이언트(로컬 HTTP 서버: 요청 모양 · 응답 읽기 · 4xx · 5xx · timeout · 연결 불가)

## F002에 없어서 정한 것

- **채우기 러너는 `infrastructure/adapter/inbound/job`에 둔다.** HTTP도 Kafka도 아닌 진입점이다. 판단은 하지 않고 UseCase를 부르고 기다릴 뿐이다. 사용자가 이 자리를 그대로 두기로 정했다.
- **페이지 크기는 러너가 명령에 실어 넘긴다.** application은 설정을 읽지 않는다.
- **끝난 뒤의 `next_cursor`는 마지막으로 쓴 커서 그대로다.** 끝났는지는 `completed_at`만 본다.
- **읽을 수 없는 응답은 `InfrastructureUnavailableException`이다.** `data` · `items`가 없거나 행의 값이 VO가 되지 않으면 그 페이지를 넘기지 않고 다시 한다.
- **`catalog`의 400(커서 거절)도 같은 주기로 다시 한다.** 로그와 실패 지표가 쌓이고 진행 자리는 그대로다. 푸는 방법은 F002 §5.5 "다시 채우기"다.

## 확인하지 못한 것

- 서비스를 띄워 보지 않았다. `@KafkaListener` · 로드밸런스 필터 · `commerce.display.*` 바인딩은 Config Server · Eureka · Kafka · DB가 있어야 뜬다. 로컬 `./dev up` 뒤 `display-service`를 띄워 확인한다: `catalog`에서 상품을 공개하면 `product_copy`에 행이 생기고, `product_copy_backfill.completed_at`이 찬다.
- 그 뒤 홈서버에서 떴다: 설정 바인딩 · 컨슈머 그룹 배정 · 로드밸런스 조회가 돌았고 사본 채우기가 끝났다 ([10](10-verify.md) "홈서버 적용"). 로컬에서 띄우는 것과, 리스너가 실제 레코드를 받아 사본을 고치는 것은 아직 보지 못했다.

## 확인 기준

- `./gradlew :services:display-service:test`가 통과한다.
