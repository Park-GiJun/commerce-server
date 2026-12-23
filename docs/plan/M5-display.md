# M5. 전시: display-service로 메인 화면의 다섯 영역을 채운다

> 상태: 진행 중. 01 · 03 · 04 · 05 · 06과 10의 앞부분(단계 1~4)이 끝나 운영의 메인이 이벤트 · 기획전을 `display-service`에서 읽는다. 07 · 08 · 09와 10의 나머지가 남았다 · 작성: 2026-12-08 · 근거: [F002](../design/F002-display-main.md) · [ADR-0012](../adr/0012-display-service.md) · [ADR-0010](../adr/0010-read-replica-for-query-api.md) · [F001 §4 · §6 · §7](../design/F001-core-commerce-loop.md). 선행: M1 (상품 공개 · 주문 · 결제가 돌아 `product.published` · `order.paid`가 나온다)

## 목표

**관리자가 행사와 기획전을 만들어 공개하고, 결제된 주문이 인기상품 · 실시간랭킹에 반영되고, 회원이 자기가 산 분류의 맞춤상품을 본다. 콘솔의 메인 화면이 더미 대신 gateway 경유로 같은 다섯 영역을 보여 준다.**

콘솔의 메인 화면(더미)은 M4에서 먼저 만든다 ([M4](M4-console.md) 단계 08). 이 마일스톤은 백엔드다.

## 완료 기준 (DoD)

- [ ] `display-service`가 로컬 · 홈서버에서 설정을 받아 뜨고 Eureka에 등록되고 `commerce_display`에 붙는다. gateway가 `/api/display/**` · `/api/admin/display/**`를 넘긴다. (홈서버에서 확인했다, [10](M5/10-verify.md) "홈서버 적용". 로컬에서는 띄워 보지 않았다)
- [x] 행사 · 기획전: 생성(`DRAFT`) → 공개 → 기간 안에서 공개 조회에 보인다 → 종료하면 사라진다. 기간 밖 · `DRAFT` · `ENDED`는 공개 조회에 없다. 노출 판정이 `Clock`을 바꿔 가며 테스트된다. ([04](M5/04-promotion-exhibition.md) 단계 8)
- [x] `catalog`의 `GET /internal/products`가 공개 상품만 공개 순으로 페이지를 끊어 주고, gateway로는 닿지 않는다. `ProductInternalQueryWebAdapter`가 `CatalogArchitectureTest`의 이름 · 경로 규칙을 지킨다. ([05](M5/05-catalog-internal-query.md). gateway 라우트에 `/internal/**`가 없다. 그것을 직접 보는 gateway 테스트는 없다)
- [x] 사본 채우기: 사본이 빈 `display`를 띄우면 브로커에 이벤트가 없는 공개 상품까지 `product_copy`에 들어오고 채우기 기록에 `completed_at`이 찍힌다. 다시 띄워도 `catalog`를 부르지 않는다. (앞 문장은 홈서버에서 봤다, [10](M5/10-verify.md) "홈서버 적용". 뒤 문장은 `ProductCopyCommandHandlerTest`가 본다)
- [ ] 채우는 중에 `catalog`를 내리면 진행 자리가 그대로이고, 올리면 같은 커서에서 이어 끝난다. 그동안 `display`의 리스너와 조회 API가 돈다. 채우는 동안 들어온 `product.published`와 겹쳐도 사본이 한 행이고 값이 같다. (실패한 뒤 같은 커서로 다시 하는 길은 테스트와 홈서버의 첫 기동에서 봤다. `catalog`를 내렸다 올리는 것과 그동안 리스너 · 조회 API가 도는 것은 띄워서 보지 않았다)
- [x] 사본에 없는 상품을 넣은 기획전은 422다. 끝 시각이 지난 것의 공개는 422, `DRAFT`가 아닌 것의 공개는 409다. ([04](M5/04-promotion-exhibition.md) 단계 4 · 8)
- [ ] 결제 승인된 주문의 줄 수량이 분 · 시 버킷에 들어가고, `GET /api/display/rankings/realtime` · `popular`가 F002 §2의 동률 규칙대로 준다. 결제하지 않은 주문 · 취소 · 만료된 주문은 순위에 없다.
- [ ] 같은 `order.paid`를 두 번 넣어도 버킷 수량 · 구매 이력 · `processed_event` 행 수가 그대로다.
- [ ] 버킷 정리가 보존이 지난 버킷만 지우고, 정리가 멈춰 있어도 순위가 같다.
- [ ] 맞춤상품: 주문이 없는 회원은 전체 인기상품(`POPULAR`), 결제한 회원은 그 분류의 아직 사지 않은 인기상품(`PURCHASED_CATEGORY`)을 받는다. 토큰이 없으면 401이다. `recommend`의 갈래마다 단위 테스트가 있다.
- [ ] 감사 쿼리: 버킷이 차 있는 구간에서 상품마다 `MINUTE` 버킷의 합 = `HOUR` 버킷의 합이다 (F002 §9-3).
- [ ] 집계를 다시 만드는 절차(F002 §8.4)를 한 번 돌려 순위가 같게 나온다.
- [ ] 콘솔의 메인 화면이 `CommerceApi`의 HTTP 구현으로 같은 다섯 영역을 보여 준다. 화면 코드는 고치지 않는다. (다섯 가운데 이벤트 띠 · 배너와 기획전이 됐다, [10](M5/10-verify.md) 단계 1. 인기상품 · 실시간랭킹 · 맞춤상품은 더미다)

## 단계

| # | 파일 | 범위 | 서비스 |
|---|---|---|---|
| 00 | [M5/00-decisions.md](M5/00-decisions.md) | 만드는 순서와 그 때문에 옮긴 할 일을 정한다. 아래 "먼저 정할 설계"에 남은 항목은 그 단계 전에 정해 F002 · ADR에 적는다 | 문서 |
| 01 | [M5/01-scaffold.md](M5/01-scaffold.md) | 모듈 `services/display-service`(포트 19624, 패키지 `com.gijun.commerce.display`), `DisplayArchitectureTest`, `config-repo/display-service.yml`, gateway 라우트 · 공개 경로, `DISPLAY_DB` · `DISPLAY_DB_READ`, `infra/init-databases.sql` · `infra/db/display/V1__init.sql`, `KafkaTopicsConfig`. 아래 "01의 문서 · 설정 할 일" | display · platform · infra |
| 02 | M5/02-contracts.md | `CategoryId`를 `libs/contracts/vo`로, `ProductPublishedV1.categoryId`가 실려 있는지 확인 (M1에서 싣는다). 필드가 없는 레코드를 `null`로 읽는 테스트 | contracts · catalog |
| 03 | [M5/03-tables.md](M5/03-tables.md) | 표 일곱(F002 §5.1, 채우기 기록 `product_copy_backfill` 포함): 마이그레이션 · Exposed `object` · 왕복 테스트 | display |
| 04 | [M5/04-promotion-exhibition.md](M5/04-promotion-exhibition.md) | 행사 · 기획전: 값 타입, 상태 전이, 노출 판정(`isVisible`), 관리자 API · 공개 조회, `DisplayErrorCode` | display |
| 05 | [M5/05-catalog-internal-query.md](M5/05-catalog-internal-query.md) | `catalog`의 내부 조회 `GET /internal/products?size=&cursor=`(F002 §6): `ProductInternalQueryWebAdapter`, query UseCase · 핸들러(`read { }`), 공개 순 keyset 쿼리와 커서, `CatalogArchitectureTest`. 아래 "05의 catalog 할 일" | catalog |
| 06 | [M5/06-product-copy.md](M5/06-product-copy.md) | 상품 사본: `product.published` 리스너(upsert), `catalog` 조회 클라이언트(OpenFeign, timeout 명시, [ADR-0019](../adr/0019-openfeign-resilience4j-for-internal-queries.md)), 사본 채우기 작업(기동 때 시작, 페이지 · 진행 자리 한 트랜잭션, 실패하면 같은 커서로 재시도, F002 §5.5) | display |
| 07 | M5/07-sales.md | `order.paid` 리스너 → 판매 버킷 · 구매 이력 (`bucketsOf`, 쓰는 순서, 멱등), `order.paid`의 보존 90일. 아래 "07의 토픽 보존 할 일" | display · contracts · infra |
| 08 | M5/08-ranking.md | 순위 조회 둘(`windowOf`, 동률 규칙), 버킷 정리(`sweepCutoff`, 주기 설정) | display |
| 09 | M5/09-recommendation.md | 맞춤상품(`recommend`), 회원용 조회 | display |
| 10 | [M5/10-verify.md](M5/10-verify.md) | 콘솔의 HTTP 구현에 전시 API를 잇는다, 처음 데이터(`infra/seed/display.json`), 홈서버 배포 등록(compose · `deploy.sh`), 감사 쿼리, 다시 만들기 · 다시 채우기 절차, 한 바퀴 확인 | 전부 |

단계 파일은 그 단계를 시작할 때 만든다. 진행 상황은 단계 파일에만 적는다.

순서는 01 → 03 → 04 → 05 → 06 → 10의 앞부분(행사 · 기획전을 콘솔에 잇기 · 처음 데이터 · 배포 등록) → 07 → 08 → 09 → 10의 나머지다 ([00](M5/00-decisions.md)). 02는 M1에서 끝났다.

**01의 문서 · 설정 할 일** (서비스가 실제로 여덟이 되는 때 맞추는 것. 끝났다: [01](M5/01-scaffold.md) 단계 2 · 4 · 7)

- `CLAUDE.md`: "모듈과 포트" 표의 `display-service` 행에서 "M5 예정" 표시를 뗀다. 지금의 사실을 적은 숫자("인프라"의 "DB 7개")를 8개로 맞춘다. 서비스 목록 · 패키지 루트 · 에러코드 enum · DB URL 환경변수 · 불변식 3의 소유자는 이미 `display`를 담고 있다.
- ADR-0006(버전 설정이 있는 서비스 수) · ADR-0007(database 수) · ADR-0010(풀 수 8 × 5 = 40) · `config-repo/application.yml`의 풀 주석 · `infra/db/README.md`의 database 수.
- gateway `SecurityConfig`: `GET /api/display/**`를 `permitAll`에 더하되 `/api/display/recommendations/**`는 인증을 요구한다 (더 좁은 규칙을 먼저 둔다). `config-repo/api-gateway.yml`에 display 라우트(`/api/display/**` · `/api/admin/display/**`).
- `display`는 토픽을 만들지 않는다. `CommerceTopics`의 토픽 목록과 파티션 수는 그대로다. 바뀌는 것은 `order.paid`의 보존 하나다 (아래 "07의 토픽 보존 할 일").
- `config-repo/display-service.yml`: `commerce.display.copy-backfill-page-size`(50) · `copy-backfill-retry-interval`(30초) · `catalog-client-timeout`(3초). `bucket-sweep-interval`(10분)은 08에서 더한다. `catalog`의 주소는 적지 않는다 (`lb://catalog-service`).

**07의 토픽 보존 할 일** (`order.order.paid.v1`만 90일, F002 §7 "토픽의 보존")

- `libs/contracts`의 `CommerceTopics`: 토픽별 보존을 파티션 수(`PARTITIONS`)와 같은 자리에 둔다. 적지 않은 토픽은 기본 7일이고 `order.paid`만 90일이다. DLT는 원본의 보존을 따르지 않고 기본이다.
- `:libs:contracts:generateTopics`와 `infra/kafka/topics.txt`: 줄의 형식에 보존을 더한다 (`<토픽> <파티션 수> <보존 ms>`). `TopicsFileTest`가 보존의 어긋남도 잡는다.
- `infra/kafka/create-topics.sh`: 고정값 `RETENTION_MS` 대신 줄의 보존으로 만든다. 이미 있는 토픽은 `--if-not-exists`가 건너뛰므로 보존이 다르면 `kafka-configs.sh --alter --add-config retention.ms=`로 맞추고, 끝의 검증이 파티션 수와 함께 보존을 본다. 홈서버의 `order.paid`는 이미 7일로 만들어져 있어 이 길로 바뀐다.
- 로컬(`./dev up`)과 홈서버가 같은 스크립트를 쓴다. 보존을 env로 바꾸지 않는다 (ADR-0008의 이름과 같은 이유).
- `CLAUDE.md` "인프라"의 토픽 문단과 ADR-0008의 "정본은 `CommerceTopics`" 문장에 보존을 더한다.

**05의 catalog 할 일** (`display`를 위해 `catalog`에 생기는 것은 이것뿐이다. 끝났다: [05](M5/05-catalog-internal-query.md))

- `GET /internal/products?size=&cursor=`: `PUBLISHED`만, `published_at` 오름차순 · `product_id` 오름차순, 행에 `productId` · `categoryId` · `name` · `price` · `imageUrl` · `publishedAt`. 표 · 인덱스 · 마이그레이션은 바뀌지 않는다 (공개 목록의 인덱스를 거꾸로 읽는다).
- 조회만 있다. `*InternalCommandWebAdapter`는 만들지 않는다. gateway 라우트에 `/internal/**`를 더하지 않는다.
- `catalog`는 `display`를 모른다. 이벤트를 다시 내보내지 않고, `display`에 맞춘 설정이 없다.
- ADR-0010의 엔드포인트 표대로 `read { }`(primary)로 읽는다.

## 먼저 정할 설계 (코드보다 문서)

- **단계 08 전에 — 순위 조회의 비용.** 창 안의 버킷 합이 조회마다 도는 것으로 충분한지 홈서버에서 잰다. 모자라면 미리 합친 표 또는 Redis를 ADR로 정한다 (ADR-0012 대안).

## 알려진 남은 일

단계의 체크박스에 들어 있지 않거나 여러 단계에 흩어진 것을 모아 둔다. 끝나면 지운다.

**운영 (홈서버)**

- `display-service`의 지표 수집 대상이 등록되지 않았다. lab-server 저장소의 Alloy scrape 대상에 더하는 일이고 이 저장소의 몫이 아니다 ([deploy/README.md](../../deploy/README.md) "처음 한 번" 10).
- 리스너가 실제 `product.published` 레코드를 받아 사본을 고치는 것을 운영에서 본 적이 없다. 운영의 상품은 SQL로 넣어 이벤트가 나간 적이 없다 ([M1 "알려진 남은 일"](M1-core-loop.md)). 관리자의 상품 공개가 운영에 연결되면 본다.
- 운영에서 `infra/seed/display.sh`를 다시 돌리는 멱등 확인을 하지 않았다 (가짜 서버로만 봤다).
- 로컬에서 `display-service`를 띄워 본 적이 없다 ([06](M5/06-product-copy.md) "확인하지 못한 것").

**로그인이 gateway에 연결되면 바꿀 것**

- `infra/seed/display.sh`를 서비스 직접 호출에서 gateway + 관리자 토큰으로 바꾸고, 콘솔의 관리자 이벤트 · 기획전 화면을 gateway에 잇는다 ([10](M5/10-verify.md) 단계 6).
- 콘솔의 관리자 전시 모델(`client/core`의 `AdminPromotion` · `AdminExhibition`)에 `createdAtMillis`가 있다. 서버의 관리자 응답은 감사 값을 싣지 않으므로(F002 §6) 화면을 gateway에 이을 때 이 칸을 뺀다. 지금은 더미(`client/demo`)만 채우고 화면은 쓰지 않는다.

**정하지 않은 것**

- `infrastructure/adapter/inbound/job`에 대한 아키텍처 규칙이 없다. `ServiceArchitectureSpec`에 이 패키지를 보는 규칙이 없다. 지금 이 자리를 쓰는 것은 `ProductCopyBackfillRunner` 하나다 ([06](M5/06-product-copy.md) "F002에 없어서 정한 것"). 둘째가 생기기 전에 이름 · 의존(UseCase만 부른다)을 규칙으로 걸지 정한다.

## M5에서 하지 않는 것

- F002 §11의 것 전부: 조회수 · 찜 기준 순위, 기계 학습 추천, 비로그인 개인화, 분류별 순위, 행사 · 기획전 수정, 품절 반영, 결제 후 취소의 차감
- 사본과 `catalog`를 주기마다 맞춰 보는 일, 사본에 없는 상품을 만날 때마다 `catalog`에 묻는 일 — 사본 채우기는 처음 한 번이다 (F002 §5.5)
- Redis · 캐시 — 필요가 측정되면
- 관리자 콘솔의 행사 · 기획전 화면을 새로 만드는 일 — M4 단계 08에서 더미로 만들었다. 이 마일스톤은 단계 10에서 그 화면을 gateway에 잇는다
