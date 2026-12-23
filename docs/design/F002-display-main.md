# F002. 전시: 메인 화면의 행사 · 기획전 · 인기상품 · 실시간랭킹 · 맞춤상품

- 상태: Accepted · 2026-12-08
- 관련: [F001](F001-core-commerce-loop.md) · [ADR-0012](../adr/0012-display-service.md) · [ADR-0003](../adr/0003-order-saga-and-data-ownership.md) · [ADR-0004](../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0008](../adr/0008-kafka-topic-and-group-prefix.md) · [ADR-0010](../adr/0010-read-replica-for-query-api.md) · [M5](../plan/M5-display.md) · [M4](../plan/M4-console.md)
- 목차: [1 요약](#1-한-줄-요약) · [2 전시 규칙](#2-전시-규칙) · [3 용어](#3-용어) · [4 서비스 경계](#4-서비스-경계) · [5 데이터](#5-데이터) · [6 API](#6-진입점-api-gateway-뒤) · [7 이벤트 계약](#7-이벤트-계약) · [8 흐름](#8-흐름) · [9 불변식](#9-정합성-불변식) · [10 마일스톤](#10-마일스톤) · [11 하지 않는 것](#11-하지-않는-것)

## 1. 한 줄 요약

메인 화면은 전체 상품 목록이 아니라 전시다. 관리자가 만든 행사(알림 띠 · 배너)와 기획전, 결제된 판매 수량으로 집계한 인기상품 · 실시간랭킹, 회원이 산 분류에서 고른 맞춤상품의 다섯 영역을 보여 준다.

- 전시는 여덟 번째 서비스 `display`가 소유한다 (ADR-0012). 행사 · 기획전은 `display`의 정본이고, 인기상품 · 실시간랭킹 · 맞춤상품은 다른 서비스의 이벤트로 만든 **사본과 집계**다.
- `display`는 다른 서비스의 상태를 바꾸지 않고 이벤트를 내지 않는다. 이벤트를 받아 읽기 모델을 만든다. 다른 서비스에 보내는 HTTP는 조회 하나다: 상품 사본을 처음 채울 때 `catalog`의 공개 상품을 읽는다 (§5.5).
- 이 문서가 전시의 규칙 · 데이터 · API · 불변식의 정본이다. 판매 규칙 · 주문 흐름 · 이벤트 계약의 정본은 F001이고, 어긋나면 F001이 맞다.

## 2. 전시 규칙

| 항목 | 정한 것 |
|---|---|
| 메인 화면 | 다섯 영역이다: 행사(알림 띠 · 배너) · 기획전 · 인기상품 · 실시간랭킹 · 맞춤상품. 영역마다 조회 API가 따로 있고, 한 영역이 실패하거나 비어도 다른 영역은 그대로 보인다. 빈 영역은 화면에서 숨긴다. 영역이 화면의 어디에 어떤 모양으로 놓이는지는 콘솔이 정한다 (`client/README.md` "화면"): 기획전은 한 번에 하나만 펴 보이고, 인기상품은 본문이 아니라 상단 분류 줄의 순위 띠로 구매자 화면 어디서나 보인다. 전체 상품 목록(F001 §5.2 "상품 찾기")은 메인이 아니라 분류 · 검색으로 들어가는 화면이다 |
| 행사 | 관리자가 만드는 알림 한 건이다. 자리는 둘이다: 알림 띠(`STRIP`, 화면 맨 위의 글 한 줄)와 배너(`BANNER`, 이미지). 제목 · 기간 · 이미지 주소 · 연결 주소 · 노출 순서를 가진다. 배너는 이미지 주소가 있어야 하고, 띠는 없어도 된다. 상품을 갖지 않는다 |
| 기획전 | 관리자가 만드는 상품 묶음이다. 제목 · 설명 · 기간 · 노출 순서와, 순서가 있는 상품 1~20개를 가진다. 공개된 상품(`display`의 사본에 있는 상품)만 넣는다 |
| 상태 | 행사와 기획전은 `DRAFT`(초안) → `PUBLISHED`(공개) → `ENDED`(종료)다. 초안은 공개하지 않고 버릴 수 있다 (`DRAFT` → `ENDED`). 되돌리지 않는다. 만든 뒤에는 내용을 고치지 않는다. 틀렸으면 종료하고 새로 만든다 |
| 기간과 노출 | 기간은 시작 시각(포함)부터 끝 시각(제외)까지다. **노출**은 상태가 `PUBLISHED`이고 지금이 기간 안일 때다. 기간이 지나도 상태는 `PUBLISHED`에 남고 노출만 멈춘다 (상태를 바꾸는 스캐너를 두지 않는다). 관리자가 기간 전에 내리려면 종료한다. 판정은 `Clock`을 주입받는 순수 함수다 |
| 노출 순서와 상한 | 노출 순서(0~999)가 작은 것부터, 같으면 시작 시각이 늦은 것부터다. 공개 조회는 노출 중인 띠 1건, 배너 5건, 기획전 5건까지만 준다 |
| 판매 수량 | 인기상품 · 실시간랭킹의 기준은 **결제된 판매 수량** 하나다. 결제가 승인돼 `PAID`가 된 주문(`order.order.paid.v1`)의 줄 수량을 상품별로 합한다. 조회수 · 찜 · 리뷰는 없다. 결제하지 않은 주문, 거절 · 취소 · 만료된 주문은 세지 않는다. 늦은 승인(F001 §8.3)은 `order.paid`가 나가지 않으므로 세지 않는다 |
| 인기상품 | 최근 7일의 판매 수량 순위다. 시 단위 버킷 168개를 합한다 |
| 실시간랭킹 | 최근 1시간의 판매 수량 순위다. 분 단위 버킷 60개를 합한다 |
| 순위의 동률 | 판매 수량이 많은 쪽이 앞이다. 같으면 창 안에서 가장 최근에 팔린 쪽(가장 늦은 버킷)이 앞이고, 그래도 같으면 `product_id`가 작은 쪽이 앞이다 |
| 순위에 드는 상품 | 창 안에 판매가 한 개 이상 있고 `display`가 사본을 가진 상품이다. 판매가 없는 상품은 순위에 없다. 공개 전(`DRAFT`) 상품은 사본도 판매도 없어 들지 않는다. 분류가 비활성이 된 상품은 판매 상태가 그대로이므로(F001 §2 "분류 비활성화") 순위에도 그대로 든다 |
| 순위의 크기 | `size` 1~50, 기본 20이다 (F001 목록의 `size`와 같다). 페이지는 없다. 순위는 조회할 때마다 다시 계산돼 커서가 가리킬 고정된 자리가 없다. 51위 아래는 주지 않는다 |
| 맞춤상품 | 로그인한 회원에게만 준다. 회원이 결제한 상품의 소분류에서, 그 회원이 아직 사지 않은 인기상품(최근 7일)을 고른다. 결제한 주문이 없거나 산 상품의 분류를 모르면 전체 인기상품을 준다. 규칙 기반 순수 함수다 (§5.4) |
| 집계의 지연 | 집계와 사본은 이벤트를 소비한 만큼만 맞다. 결제 직후의 판매가 순위에 보이기까지 소비 지연 + 조회 replica 지연(ADR-0010)이 걸린다. 지연이지 오류가 아니다 (F001 §4-4) |

**값 표현**

- 수량은 `Quantity`, 가격은 `Money`다 (F001 §3). 부동소수점은 쓰지 않는다.
- 시각은 UTC `Instant`다. 기간 · 창 · 버킷 정리의 "지금"은 `Clock`을 주입받는다. SQL의 `now()`를 쓰지 않고 `Clock`에서 잡은 시각을 조건 값으로 넘긴다.
- 버킷의 자리는 처리한 시각이 아니라 **결제 시각(`paidAt`)** 으로 정한다. 같은 이벤트를 다시 처리해도 같은 버킷이다.

## 3. 용어

이름을 새로 지을 때는 F001 §3을 먼저 보고, 전시의 용어는 이 표를 본다. 없으면 여기에 먼저 더한다.

| 용어 | 영문 (코드) | 뜻 |
|---|---|---|
| 전시 | `display` | 메인 화면에 무엇을 보여 줄지 정하는 일과 그 서비스 |
| 메인 화면 | `main` | 콘솔의 첫 화면. 전시의 다섯 영역을 놓는다 |
| 행사 | `promotion` | 관리자가 만드는 알림 한 건(알림 띠 또는 배너). 화면의 문구는 "이벤트"다. 문서와 코드에서는 Kafka 이벤트 · 흔적 표(`order_event` · `processed_event`)의 "이벤트"와 헷갈리지 않게 "행사"(`promotion`)라고 쓴다 |
| 자리 | `placement` (`PromotionPlacement`) | 행사가 놓이는 곳. `STRIP` · `BANNER` |
| 알림 띠 | `STRIP` | 화면 맨 위의 글 한 줄. 이미지가 없어도 된다 |
| 배너 | `BANNER` | 메인 화면 위쪽의 이미지. 이미지 주소가 있어야 한다 |
| 연결 주소 | `link_url` (`linkUrl`) | 행사를 눌렀을 때 가는 주소. 없을 수 있다 |
| 기획전 | `exhibition` | 관리자가 만드는 상품 묶음. 제목 · 설명 · 기간과 순서 있는 상품을 가진다 |
| 기획전 상품 | `exhibition_product` | 기획전에 든 상품 하나와 그 순서(`position`) |
| 행사와 기획전의 차이 | - | 행사는 **알림**이다. 상품을 갖지 않고 누르면 연결 주소로 간다. 기획전은 **상품 묶음**이다. 자기 화면(기획전 상세)에 상품을 순서대로 보여 준다. 배너의 연결 주소가 기획전 상세를 가리킬 수는 있지만 둘은 따로 만들고 따로 끝난다 |
| 기간 | `starts_at` · `ends_at` | 노출을 시작하는 시각(포함)과 끝내는 시각(제외) |
| 노출 | `visible` | 상태가 `PUBLISHED`이고 지금이 기간 안이라 공개 조회에 나오는 것. 저장하는 값이 아니라 판정이다 |
| 노출 순서 | `display_order` (`displayOrder`) | 노출 중인 것들 사이의 순서. 0~999, 작은 것이 앞 |
| 종료 | `end` | 관리자가 행사 · 기획전을 `ENDED`로 끝내는 일. 기간이 지난 것과 다르다 |
| 판매 수량 | `sold quantity` (`quantity`) | 결제된 주문의 줄 수량을 상품별로 합한 값. `display`의 집계다. 재고의 판매 확정(`commit`, F001 §3)과 같은 사건을 따로 센 사본이다 |
| 판매 버킷 | `sales_bucket` | 상품 하나의 판매 수량을 시간 조각 하나에 합한 행 |
| 버킷 단위 | `granularity` (`BucketGranularity`) | `MINUTE`(분) · `HOUR`(시) |
| 창 | `window` | 순위가 합하는 버킷의 범위. 실시간랭킹은 분 버킷 60개, 인기상품은 시 버킷 168개 |
| 인기상품 | `popular` | 최근 7일의 판매 수량 순위 |
| 실시간랭킹 | `realtime` | 최근 1시간의 판매 수량 순위 |
| 순위 | `rank` (`ranking`) | 판매 수량 순으로 매긴 1부터의 번호와 그 목록 |
| 버킷 정리 | `bucket sweeper` | `display` 안에서 주기마다 돌며 보존 기간이 지난 판매 버킷을 지우는 작업 (§5.3) |
| 사본 채우기 | `backfill` (`product_copy_backfill`) | `display`가 `catalog`의 내부 조회로 공개 상품을 페이지마다 읽어 상품 사본에 없는 행을 넣는 일. 처음 한 번 돈다 (§5.5) |
| 채우기 기록 | `product_copy_backfill` | 사본 채우기가 어디까지 읽었는지(`next_cursor`)와 끝났는지(`completed_at`)를 적는 행 하나 |
| 구매 이력 | `member_purchase` | 회원이 결제한 상품의 사본. 회원 · 상품마다 한 행. 맞춤상품의 입력이다 |
| 맞춤상품 | `recommendation` | 회원이 산 분류의 인기상품 가운데 아직 사지 않은 것 |
| 맞춤의 근거 | `basis` (`RecommendationBasis`) | 맞춤상품을 무엇으로 골랐는지. `PURCHASED_CATEGORY`(산 분류) · `POPULAR`(전체 인기상품으로 대신했다) |

**값 타입**

- `display` 안에서만 쓰는 값은 `display`의 `domain/<agg>/vo`에 둔다: `PromotionId` · `ExhibitionId`(UUID), `PromotionTitle` · `ExhibitionTitle`(앞뒤 공백을 지운 뒤 1~60자), `ExhibitionDescription`(지운 뒤 0~500자), `LinkUrl`(`ImageUrl`과 같은 규칙: `http://` · `https://` 절대 URL 또는 `/`로 시작하는 경로, 1~2,048자), `DisplayOrder`(0~999), `DisplayPeriod`(`startsAt < endsAt`).
- 이미지 주소는 `libs/contracts/vo`의 `ImageUrl`을 쓴다.
- 분류 ID `CategoryId`는 `catalog`와 `display`가 같은 뜻으로 쓰게 되므로 `libs/contracts/vo`에 둔다 (F001 §3).

## 4. 서비스 경계

| 서비스 | 소유하는 값 (이 서비스만 바꾼다) | 받아 두는 사본 · 집계 | 하지 않는 일 |
|---|---|---|---|
| `display` | 행사, 기획전과 기획전 상품 | 상품 사본(이름 · 가격 · 대표 이미지 · 분류), 판매 버킷, 구매 이력 | 상품 · 분류 · 가격 · 재고 · 주문 상태를 바꾸는 일, 이벤트 발행, 다른 서비스에 쓰기 HTTP |

1. `display`는 다른 서비스의 DB를 읽지 않고, 다른 서비스에 쓰기 HTTP를 보내지 않는다. 값은 이벤트로 받는다. 동기 조회는 하나뿐이다: 상품 사본을 처음 채울 때 `catalog`의 공개 상품을 읽는다 (`GET lb://catalog-service/internal/products`, §5.5). 서비스 간 동기 조회는 `order → cart`(F001 §4-2)와 이것으로 둘이 된다. 조회를 부르는 것은 채우기 작업뿐이다. 리스너 · 조회 API · 관리자 명령은 `catalog`를 부르지 않는다.
2. 다른 서비스는 `display`를 모른다. `catalog`는 내부 조회를 열어 둘 뿐이다. `display`가 죽어도 상품 찾기 · 주문 · 결제 · 배송은 그대로 돈다. 메인 화면의 영역만 비고, 이벤트는 브로커에 쌓였다가 다시 뜨면 소비된다. 거꾸로 `catalog`가 죽어 있으면 사본 채우기만 늦어진다. `display`의 부팅 · 리스너 · 조회 API는 그대로 돈다.
3. `catalog`는 상품과 분류만 안다. 순위 · 행사 · 기획전을 갖지 않는다.
4. 판매 버킷과 구매 이력은 사본이다. 정본은 `order`의 주문과 `inventory`의 원장이다. 사본으로 돈 · 재고 · 주문을 판단하지 않는다 (§9).
5. 관리자 기능은 `/api/admin/display/**`다. gateway가 `ADMIN` 역할만 통과시킨다 (ADR-0004).

## 5. 데이터

DB는 `commerce_display`다. 다른 DB처럼 `processed_event(consumer, event_id)` · `outbox`가 있다 (`V1__init.sql`). `display`는 이벤트를 내지 않으므로 `outbox`는 비어 있다.

### 5.1 `commerce_display`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `promotion` | `promotion_id`, `placement`, `title`, `image_url`, `link_url`, `starts_at`, `ends_at`, `display_order`, `status`, `created_at`, `created_by`, `updated_at`, `updated_by`, `published_at`, `ended_at` | PK `promotion_id`. `placement IN ('STRIP','BANNER')`. `BANNER`이면 `image_url` NOT NULL. `starts_at < ends_at`. `display_order` 0~999. 상태 `DRAFT` → `PUBLISHED` → `ENDED`, `DRAFT` → `ENDED`. 상태와 시각의 짝을 CHECK로 |
| `exhibition` | `exhibition_id`, `title`, `description`, `starts_at`, `ends_at`, `display_order`, `status`, `created_at`, `created_by`, `updated_at`, `updated_by`, `published_at`, `ended_at` | PK `exhibition_id`. `starts_at < ends_at`. `display_order` 0~999. 상태와 시각의 짝은 `promotion`과 같다 |
| `exhibition_product` | `exhibition_id`, `position`, `product_id` | PK (`exhibition_id`, `position`). (`exhibition_id`, `product_id`) UNIQUE. `position` 1~20. FK `exhibition_id` → `exhibition` |
| `product_copy` | `product_id`, `category_id`, `name`, `price`, `image_url`, `published_at` | PK `product_id`. 공개된 상품의 사본. `catalog.product.published.v1`과 사본 채우기(§5.5)가 쓴다. `category_id` · `image_url`은 NULL일 수 있다 |
| `product_copy_backfill` | `source`, `next_cursor`, `started_at`, `completed_at` | PK `source`. `source IN ('CATALOG_PRODUCT')`이라 행은 많아야 하나다. `next_cursor`는 NULL(처음부터)이거나 `catalog`가 준 커서 그대로다. `completed_at`이 NOT NULL이면 끝났다 |
| `sales_bucket` | `granularity`, `product_id`, `bucket_start`, `quantity` | PK (`granularity`, `product_id`, `bucket_start`). `granularity IN ('MINUTE','HOUR')`. `quantity > 0`. `bucket_start`는 그 단위로 내림한 시각 |
| `member_purchase` | `user_id`, `product_id`, `quantity`, `first_paid_at`, `last_paid_at` | PK (`user_id`, `product_id`). `quantity > 0`. `first_paid_at <= last_paid_at` |

- `promotion` · `exhibition` · `exhibition_product` 행은 지우지 않는다 (F001 §9-8). 상태가 바뀐 때는 `published_at` · `ended_at`에 남는다. 내용은 만든 뒤 바뀌지 않으므로 흔적 표를 따로 두지 않는다.
- `promotion` · `exhibition`은 관리자가 직접 만들고 상태를 바꾸는 표라 감사 컬럼(`created_by` · `updated_at` · `updated_by`)을 둔다. 규칙은 F001 §5 "감사 컬럼"과 같다 ([ADR-0016](../adr/0016-audit-columns-on-human-edited-tables.md)). 만들기 · 공개 · 종료 명령이 `X-User-Id`의 행위자와 `Clock`의 시각을 적는다. `exhibition_product`는 기획전을 만들 때 넣고 고치지 않아 두지 않는다. 이벤트로 바뀌는 `product_copy` · `sales_bucket` · `member_purchase` · `product_copy_backfill`에도 두지 않는다.
- `sales_bucket`은 창이 지나면 지운다. 창이 지난 버킷은 다시 쓰이지 않는 집계의 조각이다 (§5.3). F001 §5의 "행은 지우지 않는다"는 정본 · 원장 · 흔적 표의 규칙이고(F001 §9-8), 다시 만들 수 있는 집계인 판매 버킷은 그 예외다. `member_purchase` · `product_copy`는 지우지 않고 upsert로 고친다. `product_copy_backfill`은 진행 자리를 적는 운영 기록이고, 다시 채울 때만 지운다 (§5.5).
- `exhibition_product.product_id`에는 `product_copy`로의 FK를 두지 않는다. 사본은 다시 만들 수 있는 값이라 정본 표가 기대지 않는다. 사본에 있는지는 기획전을 만드는 명령이 확인한다 (§8.1).
- 인덱스: `promotion (status, placement, display_order, starts_at DESC)`, `exhibition (status, display_order, starts_at DESC)`, `promotion (created_at DESC, promotion_id DESC)`, `exhibition (created_at DESC, exhibition_id DESC)`, `sales_bucket (granularity, bucket_start)`, `product_copy (category_id)`, `member_purchase (user_id, last_paid_at DESC)`.

### 5.2 행사 · 기획전의 상태와 노출

```mermaid
stateDiagram-v2
  [*] --> DRAFT: 관리자가 만든다
  DRAFT --> PUBLISHED: 공개
  DRAFT --> ENDED: 버린다
  PUBLISHED --> ENDED: 종료
```

| 상태 | 뜻 | 시각 |
|---|---|---|
| `DRAFT` | 만들었고 아직 공개하지 않았다. 공개 조회에 없다 | `published_at` · `ended_at` NULL |
| `PUBLISHED` | 공개했다. 기간 안이면 노출된다 | `published_at` NOT NULL |
| `ENDED` | 끝냈다 (끝). 기간이 남아도 노출되지 않는다 | `ended_at` NOT NULL |

- 상태 변경은 조건부 UPDATE(`WHERE … AND status = ?`)다. 공개는 `DRAFT`에서만 되고 다른 상태면 409다. 종료는 `DRAFT` · `PUBLISHED`에서 되고, 이미 `ENDED`이면 그대로 200이다.
- **노출 판정**은 순수 함수 `isVisible(status, period, now)`다: `status = PUBLISHED`이고 `startsAt <= now < endsAt`. 조회 쿼리는 `Clock`에서 잡은 `now`를 값으로 넘겨 같은 조건(`status = 'PUBLISHED' AND starts_at <= :now AND ends_at > :now`)으로 거른다.
- 끝 시각이 이미 지난 것은 공개하지 않는다 (422 `DISPLAY_PERIOD_ENDED`). 시작 시각이 앞으로인 것은 공개할 수 있고, 그 시각이 되면 노출된다 (예약 공개).
- 공개 조회의 순서는 `display_order` 오름차순, `starts_at` 내림차순, ID 오름차순이다. 띠는 1건, 배너는 5건, 기획전은 5건까지다 (§2).
- 기획전 상세는 상품을 `position` 순으로 주고, 상품의 이름 · 가격 · 이미지는 조회 때의 사본 값이다. 사본이 없는 상품(§8.1의 확인 뒤에는 생기지 않는다)은 뺀다.

**관리자의 목록**

관리자의 행사 목록(`GET /api/admin/display/promotions`)과 기획전 목록(`GET /api/admin/display/exhibitions`)은 모든 상태를 준다.

| 쿼리 | 값 | 없으면 | 규칙 |
|---|---|---|---|
| `status` | `DRAFT` · `PUBLISHED` · `ENDED` | 전체 | 그 상태만 |
| `size` | 1~50 | 20 | 한 페이지의 행 수 |
| `cursor` | 앞 응답의 `nextCursor` | 첫 페이지 | 같은 `status`와 함께 보낸다 |

- 순서는 `created_at` 내림차순이고 동률이면 ID 내림차순이다. 페이지는 F001 §5.2 "상품 찾기"와 같은 keyset이다. 값이 틀린 `status` · `size` · 풀 수 없는 `cursor`는 400 `INVALID_REQUEST`다.
- 행에 노출 여부(`visible`)를 함께 준다. 조회 때의 `Clock`으로 판정한 값이다.

### 5.3 판매 버킷과 순위

**버킷에 쓰기 (`order.order.paid.v1` 소비, 한 트랜잭션)**

- 순수 함수 `bucketsOf(paidAt)`가 결제 시각을 분 · 시로 내림해 버킷 자리 둘을 준다. 주문의 줄마다 두 버킷에 수량을 더한다: `INSERT … ON CONFLICT (granularity, product_id, bucket_start) DO UPDATE SET quantity = sales_bucket.quantity + EXCLUDED.quantity`.
- 같은 트랜잭션에 `member_purchase`를 upsert하고(수량을 더하고 `last_paid_at`을 더 늦은 쪽으로) `processed_event`를 쓴다 (§9-3).
- 줄은 `product_id` 오름차순으로, 한 상품 안에서는 `MINUTE` → `HOUR` → `member_purchase` 순으로 쓴다. 같은 상품을 판 주문 둘이 같은 버킷 행을 고치므로, 쓰는 순서를 맞춰 서로를 기다리지 않게 한다 (F001 §5.3의 잠금 순서와 같은 이유).
- 사본이 아직 없는 상품의 줄도 버킷에 쓴다. 버킷은 `product_id`만 있으면 된다. 순위 조회가 사본과 조인하므로 사본이 올 때까지 보이지 않을 뿐이다. `product.published`를 기다리며 재시도하지 않는다.

**창**

| 영역 | 단위 | 창 (순수 함수 `windowOf(granularity, now)`) | 버킷 수 |
|---|---|---|---|
| 실시간랭킹 | `MINUTE` | `now`를 분으로 내림한 시각에서 59분 전부터 그 분까지 | 60 |
| 인기상품 | `HOUR` | `now`를 시로 내림한 시각에서 167시간 전부터 그 시까지 | 168 |

- 지금 진행 중인 분 · 시의 버킷이 창에 든다. 창은 분 · 시 단위로 미끄러진다. "최근 1시간"은 59분~60분, "최근 7일"은 167시간~168시간이다.
- 순위는 저장하지 않는다. 조회할 때 창 안의 버킷을 상품별로 합하고 `product_copy`와 조인해 §2의 동률 규칙(`SUM(quantity)` 내림차순, `MAX(bucket_start)` 내림차순, `product_id` 오름차순)으로 줄 세워 `size`개를 자른다. 응답의 `rank`는 그 순서의 1부터다.
- 응답 행은 `rank` · `productId` · 이름 · 가격 · `imageUrl` · `categoryId`다. 판매 수량은 싣지 않는다.

**버킷 정리**

| 단위 | 보존 | 지우는 조건 (순수 함수 `sweepCutoff(granularity, now)`) |
|---|---|---|
| `MINUTE` | 2시간 | `bucket_start < now를 분으로 내림 - 2시간` |
| `HOUR` | 8일 | `bucket_start < now를 시로 내림 - 8일` |

- 버킷 정리는 `display`에 하나 돈다. 주기는 10분이다 (`commerce.display.bucket-sweep-interval`). 단위마다 `DELETE` 한 문장이고, 여러 번 돌거나 겹쳐 돌아도 결과가 같다.
- 보존은 창보다 길다. 정리가 늦거나 멈춰도 순위는 틀리지 않는다. 순위 조회가 창으로 거르기 때문이다. 정리는 표의 크기만 맡는다.
- 보존이 지난 결제 시각의 이벤트(늦은 재처리)도 버킷에 쓴다. 다음 정리가 지운다. 쓰지 않고 건너뛰는 갈래를 두지 않는다.

### 5.4 맞춤상품

맞춤상품은 순수 함수 `recommend(purchases, categoryRanking, overallRanking, size)`가 고른다. 핸들러가 `query { }` 안에서 입력 셋을 읽어 넘긴다.

| 입력 | 내용 |
|---|---|
| `purchases` | 그 회원의 `member_purchase` 행과 사본의 `category_id` |
| `categoryRanking` | 회원의 분류에 속한 상품의 인기상품 순위 (시 버킷 168개, §5.3과 같은 창 · 동률 규칙) |
| `overallRanking` | 전체 인기상품 순위 |

1. 회원의 분류는 산 상품의 소분류 가운데 가장 최근에 산 것부터(`last_paid_at` 내림차순) 5개까지다. 분류를 모르는 상품(`category_id` NULL, 사본 없음)은 건너뛴다.
2. 구매 이력이 없거나 회원의 분류가 하나도 없으면 `overallRanking`에서 이미 산 상품을 뺀 것을 주고 `basis = POPULAR`다.
3. 아니면 `categoryRanking`에서 이미 산 상품을 뺀 것을 순위 그대로 고른다. `basis = PURCHASED_CATEGORY`다.
4. `size`보다 모자라면 `overallRanking`에서 이미 산 상품과 이미 고른 상품을 뺀 것으로 뒤를 채운다. `basis`는 그대로다. 그래도 모자라면 모자란 대로 준다.

- "이미 산 상품"은 `member_purchase`에 행이 있는 상품이다. 결제된 주문만 든다 (§2 "판매 수량"과 같은 이벤트).
- `size`는 1~50, 기본 20이다. 페이지는 없다. 응답은 `basis`와 `items[]`(`productId` · 이름 · 가격 · `imageUrl` · `categoryId`)다.
- 분류의 활성 여부는 보지 않는다. `display`는 분류의 상태를 모른다 (§7).

### 5.5 상품 사본 채우기

상품 사본은 두 길로 찬다. `product.published` 이벤트(§7)와 사본 채우기다. 이 토픽의 보존이 7일이라 `display`가 처음 뜨기 7일보다 전에 공개된 상품은 이벤트가 브로커에 없다. 그 상품을 `catalog`의 내부 조회로 한 번 읽어 채운다.

**언제 도는가**

- `display`가 뜰 때 채우기 기록의 `completed_at`이 비어 있으면(행이 없는 것 포함) 채우기 작업이 백그라운드에서 돈다. 끝나면 `completed_at`을 적고, 그 뒤의 기동에서는 돌지 않는다.
- 부팅 · 리스너 · 조회 API · 관리자 명령은 채우기를 기다리지 않는다. 채우기가 끝나기 전에는 오래된 상품이 순위 · 맞춤상품에 보이지 않고 기획전에 넣으면 422다 (§8.1). 지연이지 오류가 아니다.
- `order.paid`에서 사본에 없는 상품을 만나도 `catalog`에 묻지 않는다. 버킷에만 쓰고(§5.3) 사본은 이벤트나 채우기가 가져온다. 판매 집계의 리스너가 다른 서비스의 HTTP에 기대지 않게 한다.

**한 페이지**

1. 트랜잭션 밖에서 `GET lb://catalog-service/internal/products?size=50&cursor=<next_cursor>`를 부른다 (§6 "서비스 내부 조회"). 처음에는 `cursor`를 보내지 않는다.
2. 한 트랜잭션(`write { }`)에서 응답의 상품을 `INSERT … ON CONFLICT (product_id) DO NOTHING`으로 넣고, 채우기 기록의 `next_cursor`를 응답의 `nextCursor`로 바꾼다. 처음이면 기록 행을 만들며 `started_at`을 적는다.
3. 응답에 `nextCursor`가 없으면 마지막 페이지다. 같은 트랜잭션에서 `completed_at`을 적고 끝낸다.

- 커서는 `catalog`가 만든 불투명 문자열이다. `display`는 뜻을 풀지 않고 그대로 저장하고 돌려보낸다 (F001 §3 "커서").
- 넣기와 진행 자리가 같은 트랜잭션이다. 중간에 죽으면 다시 뜬 뒤 저장된 커서부터 잇는다. 같은 페이지를 다시 읽어도 `DO NOTHING`이라 결과가 같다.
- 페이지 크기는 50이다 (`commerce.display.copy-backfill-page-size`, `catalog`가 받는 `size`의 상한).
- `started_at` · `completed_at`은 `Clock`에서 잡는다.

**이벤트와의 순서 · 중복**

- 채우기와 `product.published` 리스너는 함께 돈다. 순서를 맞추지 않는다.
- 채우기는 없는 행만 넣는다(`DO NOTHING`). 이벤트가 쓴 행을 덮어쓰지 않는다. 이벤트는 upsert다(§7). 같은 상품을 두 길이 다 쓰면 어느 쪽이 먼저든 남는 값이 같다. M1에는 상품 수정 · 가격 변경이 없어(F001 §2) 두 길의 값이 같기 때문이다.
- 상품 수정이 생기면(M2) 그 이벤트가 사본을 고친다. 채우기는 이미 있는 행을 건드리지 않으므로 더 새 값을 옛 값으로 되돌리지 않는다.
- 빠지는 상품이 없다. 채우기는 마지막 페이지를 읽은 때까지 공개된 상품을 모두 지나고(공개 순 keyset이고 공개된 행의 자리는 바뀌지 않는다), 이벤트는 컨슈머 그룹이 생긴 때의 보존 구간부터 그 뒤를 모두 지난다. 두 구간은 겹친다.

**실패**

- 조회가 실패하거나(연결 불가 · timeout · 5xx · 읽을 수 없는 응답) DB에 쓰지 못하면 진행 자리를 넘기지 않는다. 30초 뒤(`commerce.display.copy-backfill-retry-interval`) 같은 커서로 다시 한다. 횟수 상한은 없다. 페이지를 건너뛰지 않는다 (§9-6, F001 §9-11과 같은 원칙).
- 조회 클라이언트의 연결 · 응답 timeout은 3초다 (`spring.cloud.openfeign.client.config.catalog-service`). 서킷 브레이커는 공통 설정만 적용한다 ([ADR-0019](../adr/0019-openfeign-resilience4j-for-internal-queries.md)). 열려 있는 동안의 조회도 실패로 치고 같은 간격으로 다시 한다.
- `catalog`가 커서를 거절하면(400) 재시도해도 같으므로 같은 주기로 실패를 로그 · 지표에 남기며 멈춰 있다. 아래 절차로 처음부터 다시 채운다.
- 채우기가 끝나지 않은 채 오래 남는 것은 지표(`completed_at`이 빈 기록, 실패 횟수)로 본다.

**다시 채우기**

`display`를 내리고 `product_copy_backfill`의 행을 지운 뒤 올린다. `product_copy`는 비우지 않는다. 있는 행은 그대로 두고 없는 행만 들어온다. `display`가 토픽의 보존보다 오래 내려가 있어 그 사이의 `product.published`를 놓쳤을 때 쓴다.

## 6. 진입점 API (gateway 뒤)

인증 · 버전 헤더 · 오류 본문의 규칙은 F001 §6과 같다. 전시의 쓰기 요청은 돈 · 재고를 바꾸지 않으므로 `Idempotency-Key`를 받지 않는다. 같은 생성 요청을 두 번 보내면 초안이 둘 생기고, 하나를 버리면 된다.

**공개 API**

| 메서드 · 경로 | 인증 | WebAdapter | 응답 |
|---|---|---|---|
| `GET /api/display/promotions` | 없음 | `PromotionQueryWebAdapter` | 200 `strip`(노출 중인 띠 1건 또는 `null`) · `banners[]`(5건까지). 행에 `promotionId` · 제목 · `imageUrl` · `linkUrl` · 기간 |
| `GET /api/display/exhibitions` | 없음 | `ExhibitionQueryWebAdapter` | 200 `items[]`(노출 중인 기획전 5건까지). 행에 `exhibitionId` · 제목 · 설명 · 기간 · 앞 상품 4개 |
| `GET /api/display/exhibitions/{exhibitionId}` | 없음 | `ExhibitionQueryWebAdapter` | 200 기획전과 상품 전부(`position` 순). 노출 중이 아니면 404 |
| `GET /api/display/rankings/popular?size=` | 없음 | `RankingQueryWebAdapter` | 200 `items[]` (§5.3). 최근 7일 |
| `GET /api/display/rankings/realtime?size=` | 없음 | `RankingQueryWebAdapter` | 200 `items[]` (§5.3). 최근 1시간 |
| `GET /api/display/recommendations/me?size=` | 회원 | `RecommendationQueryWebAdapter` | 200 `basis` · `items[]` (§5.4) |

- gateway는 `GET /api/display/**`를 인증 없이 통과시키되 `/api/display/recommendations/**`는 회원 토큰을 요구한다. 로그인하지 않은 화면은 맞춤상품을 부르지 않는다.

**관리자 API**

| 메서드 · 경로 | WebAdapter | 응답 |
|---|---|---|
| `POST /api/admin/display/promotions` | `PromotionAdminCommandWebAdapter` | 201 `promotionId` · `DRAFT`. 본문은 `placement` · `title` · `imageUrl`(배너는 필수) · `linkUrl`(선택) · `startsAt` · `endsAt` · `displayOrder`(없으면 0) |
| `POST /api/admin/display/promotions/{promotionId}/publish` | `PromotionAdminCommandWebAdapter` | 200 `PUBLISHED` |
| `POST /api/admin/display/promotions/{promotionId}/end` | `PromotionAdminCommandWebAdapter` | 200 `ENDED` (이미 종료면 그대로 200) |
| `GET /api/admin/display/promotions?status=&size=&cursor=` | `PromotionAdminQueryWebAdapter` | 200 `items[]` · `nextCursor` (§5.2 "관리자의 목록") |
| `POST /api/admin/display/exhibitions` | `ExhibitionAdminCommandWebAdapter` | 201 `exhibitionId` · `DRAFT`. 본문은 `title` · `description` · `startsAt` · `endsAt` · `displayOrder` · `productIds[]`(1~20개, 배열의 순서가 `position`) |
| `POST /api/admin/display/exhibitions/{exhibitionId}/publish` | `ExhibitionAdminCommandWebAdapter` | 200 `PUBLISHED` |
| `POST /api/admin/display/exhibitions/{exhibitionId}/end` | `ExhibitionAdminCommandWebAdapter` | 200 `ENDED` (이미 종료면 그대로 200) |
| `GET /api/admin/display/exhibitions?status=&size=&cursor=` | `ExhibitionAdminQueryWebAdapter` | 200 `items[]` · `nextCursor` (§5.2 "관리자의 목록") |
| `GET /api/admin/display/exhibitions/{exhibitionId}` | `ExhibitionAdminQueryWebAdapter` | 200 상태와 상관없이 기획전과 상품 전부 |

**응답의 모양**

본문의 틀(`data` · `error`)은 F001 §6 "응답 본문"과 같다. 아래는 `data` 안의 필드다.

| 대상 | 필드 |
|---|---|
| 공개 조회의 행사 (`strip` · `banners[]`의 행) | `promotionId` · `title` · `imageUrl`(없으면 `null`) · `linkUrl`(없으면 `null`) · `startsAt` · `endsAt` |
| 공개 조회의 기획전 (목록의 행 · 상세) | `exhibitionId` · `title` · `description` · `startsAt` · `endsAt` · `products[]`. 목록은 앞 4개, 상세는 전부다 |
| 상품 행 (`products[]`) | `productId` · `name` · `price` · `imageUrl`(없으면 `null`) · `categoryId`(없으면 `null`). 사본의 값이다 (§5.5) |
| 관리자의 행사 (목록의 행, 생성 · 공개 · 종료의 응답) | `promotionId` · `placement` · `title` · `imageUrl` · `linkUrl` · `startsAt` · `endsAt` · `displayOrder` · `status` · `visible` · `publishedAt`(없으면 `null`) · `endedAt`(없으면 `null`) |
| 관리자의 기획전 (목록의 행, 상세, 생성 · 공개 · 종료의 응답) | `exhibitionId` · `title` · `description` · `startsAt` · `endsAt` · `displayOrder` · `status` · `visible` · `productCount` · `products[]` · `publishedAt`(없으면 `null`) · `endedAt`(없으면 `null`) |

- 기간은 `startsAt` · `endsAt` 두 필드다. 시각은 모두 ISO-8601 UTC 문자열이다.
- `promotionId` · `exhibitionId`는 서비스가 만든 UUID다 (§3). 순번이 아니므로 관리자 목록에서 만든 시각이 같은 행은 ID의 문자열 순서로 가른다 (§5.2 "관리자의 목록").
- 관리자의 응답도 감사 값(`created_at` · `created_by` · `updated_at` · `updated_by`)을 싣지 않는다 (F001 §5 "감사 컬럼", [ADR-0016](../adr/0016-audit-columns-on-human-edited-tables.md)). 관리자 목록의 순서를 정하는 만든 시각(`created_at`)은 커서 안에만 들어 있다 (§5.2 "관리자의 목록", F001 §6의 관리자 상품 목록과 같다). 상태 시각 `publishedAt` · `endedAt`은 감사 값이 아니라 싣는다.
- 관리자의 생성 · 공개 · 종료 응답은 관리자 목록의 행과 같은 모양이다. 위 표의 "201 `promotionId` · `DRAFT`" · "200 `PUBLISHED`"는 그 가운데 요지다.
- 관리자의 기획전에서 `products[]`는 생성 응답과 상세에서만 채운다. 목록의 행과 공개 · 종료의 응답은 빈 배열이고 개수는 `productCount`로 준다.
- 공개 조회의 기획전에서 사본이 없는 상품은 건너뛴다. 생성 때 사본을 확인하고 사본을 지우지 않으므로 생기지 않는 경우이고, 조회가 그 때문에 실패하지 않게 한다 (§5.2).
- 관리자 목록의 커서는 목록마다 다르다. 행사 목록의 커서를 기획전 목록에 보내면(또는 그 반대) 풀 수 없는 커서이고 400 `INVALID_REQUEST`다.

**서비스 내부 조회**

`display`가 여는 내부 조회는 없다. `display`가 부르는 내부 조회가 하나 있고 `catalog`가 연다. gateway에 열지 않는다 (F001 §6 "서비스 내부 조회").

| 메서드 · 경로 | 서비스 | 부르는 곳 | WebAdapter | 응답 |
|---|---|---|---|---|
| `GET /internal/products?size=&cursor=` | catalog | display (사본 채우기, §5.5) | `ProductInternalQueryWebAdapter` | 200 `items[]` · `nextCursor`. `PUBLISHED`만. 행에 `productId` · `categoryId` · `name` · `price` · `imageUrl`(없으면 `null`) · `publishedAt` |

- 행의 필드는 `catalog.product.published.v1`의 페이로드와 같다 (§7). 설명 · 상태 · 분류의 이름은 싣지 않는다.
- 순서는 `published_at` 오름차순이고 동률이면 `product_id` 오름차순이다. 채우는 동안 새로 공개된 상품이 뒤 페이지에 붙는다.
- `size`는 1~50, 기본 20이다. 페이지는 F001 §5.2 "상품 찾기"와 같은 keyset이다: 커서는 마지막 행의 (`published_at`, `product_id`)를 담은 불투명 문자열이고, `size + 1`행을 읽어 남으면 `nextCursor`를 준다. 분류 · 검색어 · 정렬은 받지 않는다. 값이 틀린 `size` · 풀 수 없는 `cursor`는 400 `INVALID_REQUEST`다.
- 인덱스는 공개 목록의 `product (published_at DESC, product_id DESC) WHERE status = 'PUBLISHED'`(F001 §5.2)를 거꾸로 읽는다. 새 인덱스는 없다.
- `catalog`는 primary에서 읽는다 (`read { }`, ADR-0010). 읽은 값이 다른 서비스의 사본이 된다.
- `display`의 클라이언트는 `@FeignClient(name = "catalog-service", path = "/internal/products")`이고 `@GetMapping`만 선언한다. timeout을 명시하고 fallback을 두지 않는다 (ADR-0019). Feign은 `outbound/client` 밖으로 나가지 않는다. 아웃바운드 포트는 `port/outbound/client`, 어댑터는 `outbound/client`에 둔다.

**오류 (`DisplayErrorCode`)**

| 코드 | HTTP | 언제 |
|---|---|---|
| `INVALID_REQUEST` | 400 | VO로 만들 수 없는 값: 제목 · 설명 · 주소 · 노출 순서의 규칙, `startsAt >= endsAt`, 이미지 없는 배너, `productIds[]`가 0개 · 21개 이상 · 겹침, 틀린 `size` · `status` · `cursor` |
| `PROMOTION_NOT_FOUND` · `EXHIBITION_NOT_FOUND` | 404 | 없다. 공개 조회에서는 노출 중이 아닌 기획전도 여기다 |
| `INVALID_PROMOTION_STATE` · `INVALID_EXHIBITION_STATE` | 409 | `DRAFT`가 아닌 것을 공개하려 했다 |
| `DISPLAY_PERIOD_ENDED` | 422 | 끝 시각이 지난 것을 공개하려 했다 |
| `PRODUCT_NOT_DISPLAYABLE` | 422 | 기획전에 넣은 상품의 사본이 없다 (공개되지 않았거나, 사본이 아직 오지 않았거나, 사본 채우기가 그 상품까지 가지 않았다) |

**조회의 연결 (ADR-0010)**

| 엔드포인트 | 블록 | 이유 |
|---|---|---|
| 공개 API 여섯 | `query { }` | 사람에게 보여 주고 끝나는 조회다. 집계가 원래 이벤트만큼 늦어 replica 지연이 화면의 차이를 만들지 않는다 |
| 관리자의 목록 · 상세 셋 | `query { }` | 생성 응답이 ID를, 공개 · 종료 응답이 상태를 primary 값으로 준다 |
| 기획전 생성 안의 사본 확인, 공개 · 종료 안의 상태 확인 | `read { }` · `write { }` | 명령 안의 조회다 |

## 7. 이벤트 계약

`display`는 토픽을 만들지 않고 이벤트를 내지 않는다. 기존 토픽 둘을 소비한다. 컨슈머 그룹은 `commerce-display-service`이고(ADR-0008), 리스너의 규칙(`AckMode.MANUAL`, 일반 함수, DLT)은 F001 §7과 같다.

| 토픽 | 키 | `consumer` (`processed_event`) | `display`가 읽는 필드 | 하는 일 |
|---|---|---|---|---|
| `commerce.catalog.product.published.v1` | `productId` | `display-service.product-published` | `productId`, `name`, `price`, `imageUrl`, `categoryId`, `publishedAt` | `product_copy` upsert (`ON CONFLICT (product_id) DO UPDATE`) |
| `commerce.order.order.paid.v1` | `orderId` | `display-service.order-paid` | `userId`, `lines[]`(`productId`, `quantity`), `paidAt` | 판매 버킷 · 구매 이력에 더한다 (§5.3) |

**결제된 판매 수량은 `order.order.paid.v1` 하나로 안다.** 이 이벤트는 `order`가 `payment.approved`를 받아 `PAID`로 바꾼 주문에만 나가고(F001 §8.2), 주문 줄(`lines[]`) · 회원(`userId`) · 결제 시각(`paidAt`)을 함께 싣는다. `payment.approved`(줄이 없다)와 `order.placed`(결제 전이다)를 맞춰 볼 필요가 없고, 기존 계약을 바꾸지 않는다. `inventory`가 같은 이벤트로 재고를 확정하므로(`COMMIT`) 판매 수량은 판매 확정과 같은 사건을 센다.

- `order.paid`에는 배송지(`recipientName` · `recipientPhone` · `address`)가 함께 온다. `display`는 읽지 않고 저장 · 로그하지 않는다.

**`catalog.product.published.v1`에 `categoryId`를 더한다 (필드 추가, v1 유지).** 맞춤상품이 상품의 분류를 알아야 한다. F001 §7이 미뤄 둔 "분류로 무언가를 하는 소비자"가 `display`다.

- 값은 그 상품의 소분류 ID다. `inventory` · `cart` · `order`는 이 필드를 읽지 않는다.
- 필드가 없는 레코드는 `null`로 읽는다 (대표 이미지와 같은 규칙). `category_id`가 NULL인 상품은 순위에는 들고 맞춤상품의 분류에서는 빠진다.
- 상품의 분류는 M1에서 바뀌지 않는다 (F001 §2). 분류 변경이 생기면(M2) 그 이벤트를 `display`가 소비해 사본을 고친다.
- 분류의 이름 · 나무 · 활성 여부는 싣지 않는다. `display`는 분류 ID만 안다. 화면이 분류 이름이 필요하면 `GET /api/categories`의 나무에서 찾는다.

**순서와 재처리**

- 두 토픽 사이의 순서는 맞추지 않는다. `order.paid`가 `product.published`보다 먼저 와도 버킷에 쓰고, 사본이 오면 순위에 보인다 (§5.3). "앞 단계 전" 재시도는 없다.
- 같은 이벤트가 다시 오면 `processed_event`가 흡수한다. 버킷 더하기는 멱등이 아니므로(`quantity + q`) 멱등 기록이 유일한 방어이고, 반드시 같은 트랜잭션이다 (§9-3).
- `product_copy` upsert는 `processed_event` 없이도 결과가 같지만 같은 규칙으로 기록한다.

**새 컨슈머 그룹의 시작 자리**

- `commerce-display-service`는 새 그룹이라 토픽의 맨 앞부터 읽는다 (`auto-offset-reset: earliest`, 공통 설정).
- `product.published`의 보존은 7일이다 (토픽의 기본 보존, `infra/kafka/create-topics.sh`). `display`가 처음 뜨기 7일보다 전에 공개된 상품은 `product.published`가 브로커에 남아 있지 않다. **`display`는 처음 뜨기 전에 공개된 상품의 사본도 가져야 한다** (§9-6). 그 상품은 사본 채우기가 `catalog`의 내부 조회로 가져온다 (§5.5). 이 토픽의 보존은 바꾸지 않고, `catalog`는 이벤트를 다시 내보내지 않는다 (ADR-0012 대안).

**토픽의 보존**

| 토픽 | 보존 | 이유 |
|---|---|---|
| `commerce.catalog.product.published.v1` | 7일 (기본) | 오래된 상품은 사본 채우기가 가져온다 (§5.5) |
| `commerce.order.order.paid.v1` | 90일 | 구매 이력을 다시 만들 수 있는 범위다 (§8.4) |

- 보존을 늘리는 토픽은 `order.paid` 하나다. 그 밖의 토픽과 모든 DLT는 기본 7일이다. `order.paid`를 함께 소비하는 `inventory` · `shipping`은 오프셋으로 읽으므로 보존이 길어져도 달라지지 않는다.
- `order.paid`에는 배송지가 실려 있다. 보존을 늘리면 받는 사람 · 연락처 · 주소가 브로커에 90일 남는다. `display`는 여전히 읽지 않고 저장 · 로그하지 않는다.
- 토픽마다 다른 보존의 정본은 파티션 수와 같이 `libs/contracts`의 `CommerceTopics`이고, `infra/kafka/topics.txt`와 `create-topics.sh`가 그 값을 따른다 (ADR-0008). 이미 만들어진 토픽은 보존 설정을 바꿔 맞춘다. 파티션 수와 달리 보존은 나중에 바꿔도 키의 순서를 깨지 않는다.

## 8. 흐름

### 8.1 행사 · 기획전: 만들기 → 공개 → 노출 → 종료

```mermaid
sequenceDiagram
  participant A as 관리자
  participant DI as display
  participant U as 방문자
  A->>DI: POST /api/admin/display/exhibitions (제목 · 기간 · productIds[])
  DI->>DI: 값 타입 검증 + 상품이 모두 product_copy에 있는지 + exhibition(DRAFT) + exhibition_product
  DI-->>A: 201 exhibitionId · DRAFT
  A->>DI: POST /api/admin/display/exhibitions/{id}/publish
  DI->>DI: 끝 시각이 지나지 않았는지 + DRAFT → PUBLISHED (조건부 UPDATE)
  DI-->>A: 200 PUBLISHED
  U->>DI: GET /api/display/exhibitions
  DI->>DI: Clock의 now로 노출 중인 것만 (status · 기간)
  DI-->>U: 200 items[]
  A->>DI: POST /api/admin/display/exhibitions/{id}/end
  DI->>DI: PUBLISHED → ENDED
```

- 기획전 생성은 한 트랜잭션이다. `productIds[]`의 상품이 모두 `product_copy`에 있는지 보고, 하나라도 없으면 422 `PRODUCT_NOT_DISPLAYABLE`이다. 방금 공개한 상품은 사본이 오기 전이라 거절될 수 있다. 지연이고, 다시 보내면 된다 (F001 §4-4).
- 행사의 흐름은 같고 상품 확인이 없다.
- 예: 게이밍 주변기기 브랜드 Takt의 가게라면 띠 "마우스 주간 · Akzent 무선은 한 대만 담아도 배송비가 없습니다", 배너 "방송 시작 세트"(연결 주소 `/exhibitions/{exhibitionId}`), 기획전 "방송 시작 세트"(마이크 · 붐 암 · 웹캠 · 헤드셋 · 조명을 순서대로).

### 8.2 판매 집계: 결제 → 버킷 → 순위

```mermaid
sequenceDiagram
  participant OR as order
  participant DI as display
  participant U as 방문자
  OR-)DI: order.order.paid.v1 (userId, lines[], paidAt)
  DI->>DI: 줄마다 MINUTE · HOUR 버킷 += quantity + member_purchase upsert + processed_event (한 트랜잭션)
  DI->>DI: ack
  U->>DI: GET /api/display/rankings/realtime
  DI->>DI: Clock의 now로 창을 정해 분 버킷 60개를 상품별로 합하고 사본과 조인
  DI-->>U: 200 items[] (rank 순)
  loop 10분마다
    DI->>DI: 버킷 정리: 보존이 지난 버킷을 지운다
  end
```

- 리스너는 트랜잭션이 커밋된 뒤에만 ack한다. DB에 쓰지 못하면 ack하지 않고 재시도한다 (F001 §9-11).
- 계약 위반(읽을 수 없는 값, 수량 `<= 0`)은 DLT로 간다. `display`의 DLT 적재는 집계가 그만큼 빠질 뿐 주문은 멈추지 않는다. 원인을 고친 뒤 다시 넣으면 `paidAt`의 버킷에 들어간다.

### 8.3 맞춤상품

```mermaid
sequenceDiagram
  participant U as 회원
  participant GW as gateway
  participant DI as display
  U->>GW: GET /api/display/recommendations/me (토큰)
  GW->>DI: X-User-Id
  DI->>DI: query { member_purchase + 사본의 분류, 회원 분류의 순위, 전체 순위 }
  DI->>DI: recommend(…) (순수 함수)
  DI-->>U: 200 basis · items[]
```

### 8.4 집계를 다시 만들기

판매 버킷과 구매 이력은 브로커에 남은 `order.paid`로 다시 만든다.

1. `display`를 내린다.
2. `sales_bucket` · `member_purchase`를 비우고 `processed_event`에서 `consumer = 'display-service.order-paid'`인 행을 지운다 (한 트랜잭션).
3. 컨슈머 그룹 `commerce-display-service`의 `order.paid` 오프셋을 맨 앞으로 되돌린다.
4. `display`를 올린다. 버킷은 `paidAt`으로 자리를 정하므로 처음과 같은 버킷에 쌓인다.

- 다시 만들 수 있는 범위는 `order.paid`의 보존(90일, §7 "토픽의 보존")까지다. 인기상품의 창(7일)과 실시간랭킹의 창(1시간)은 그 안이라 다시 만든 순위는 처음과 같다. 90일보다 오래된 구매 이력은 돌아오지 않는다. 그 회원은 그만큼 맞춤상품의 분류가 줄고, 남은 이력이 없으면 전체 인기상품으로 대신된다. 돈 · 재고 · 주문에는 영향이 없다.
- 다시 읽는 레코드의 대부분은 창이 지난 결제다. 그 줄도 버킷에 쓰고 다음 버킷 정리가 지운다 (§5.3 "버킷 정리"). 구매 이력에는 그대로 남는다.
- 그보다 오래된 이력의 정본은 `order`의 주문이다. `display`는 그것을 묻지 않는다. `display`가 부르는 조회는 `catalog`의 공개 상품 하나뿐이다 (§4-1).
- 상품 사본은 이 절차로 비우지 않는다. 사본을 다시 채우는 절차는 §5.5 "다시 채우기"다.

### 8.5 상품 사본 채우기

```mermaid
sequenceDiagram
  participant DI as display
  participant CA as catalog
  DI->>DI: 기동: 채우기 기록의 completed_at이 비었는가
  loop nextCursor가 없을 때까지
    DI->>CA: GET /internal/products?size=50&cursor=
    CA-->>DI: 200 items[] · nextCursor
    DI->>DI: product_copy에 없는 행만 넣는다 + next_cursor 저장 (한 트랜잭션)
  end
  DI->>DI: 마지막 페이지와 같은 트랜잭션에서 completed_at
  CA-)DI: catalog.product.published.v1 (채우는 동안에도 리스너가 upsert)
```

- 조회가 실패하면 같은 커서로 30초 뒤 다시 한다. 그동안 리스너와 조회 API는 그대로 돈다 (§5.5 "실패").

## 9. 정합성 불변식

전시의 규칙이 깨지면 화면이 틀린 것을 보여 준다. 돈과 재고는 틀어지지 않는다. `display`가 돈 · 재고 · 주문의 값을 소유하지 않기 때문이고, 그 경계가 첫 불변식이다.

F001 §9 가운데 `display`에 그대로 걸리는 것은 3(소유자는 하나다) · 8(상태는 전이로만) · 9(멱등 ID · 같은 트랜잭션) · 10(순수 함수 · `Clock`) · 11(건너뛰지 않는다)이다. 1 · 2 · 4~7(재고 · 금액 · 결제)은 `display`가 다루지 않는다. 아래는 전시의 불변식이다.

1. **집계와 사본은 정본이 아니다.** 판매 버킷 · 구매 이력 · 상품 사본으로 돈 · 재고 · 주문 상태를 판단하지 않는다. 판매 수량의 정본은 `order`의 주문과 `inventory`의 원장이다. `display`의 값은 늦을 수 있고 다시 만들 수 있다 (§8.4).
2. **`display`는 다른 서비스의 상태를 바꾸지 않는다.** 이벤트를 내지 않고, 다른 서비스에 쓰기 HTTP를 보내지 않는다. 보내는 HTTP는 사본 채우기의 조회(`catalog`의 `/internal/products`) 하나다. `display`가 멈춰도 주문 흐름은 멈추지 않고, `catalog`가 멈춰도 `display`의 리스너와 조회 API는 멈추지 않는다.
3. **한 결제는 한 번만 센다.** 버킷 · 구매 이력에 더하는 일과 `processed_event` 기록은 같은 트랜잭션이다. 버킷이 차 있는 동안 상품마다 분 버킷의 합과 시 버킷의 합은 같은 `order.paid` 줄 수량의 합이다.
4. **결제된 주문만 센다.** 판매 수량에 드는 것은 `order.order.paid.v1`의 줄뿐이다. 접수 · 결제 대기 · 거절 · 취소 · 만료된 주문은 들지 않는다.
5. **버킷은 결제 시각으로 정해진다.** 버킷의 자리는 `paidAt`의 순수 함수다. 처리한 시각 · 재처리 · 소비 지연이 자리를 바꾸지 않는다.
6. **순위에는 사본이 있는 상품만 나온다.** 공개되지 않은 상품은 보이지 않는다. 공개된 상품은 모두 사본을 가져야 한다: 브로커에 남은 것은 이벤트로, 그보다 오래된 것은 사본 채우기로 받는다 (§5.5). 채우기는 페이지를 건너뛰지 않는다. 넣기와 진행 자리는 같은 트랜잭션이고, 실패하면 같은 자리에서 다시 한다. 채우기는 이벤트가 쓴 사본을 덮어쓰지 않는다.
7. **노출은 판정이다.** 공개 조회에 나오는 행사 · 기획전은 `status = PUBLISHED`이고 지금이 기간 안인 것뿐이다. 판정은 `Clock`을 주입받는 순수 함수이고, 기간이 지났다고 상태를 바꾸지 않는다.
8. **행사 · 기획전의 상태는 전이로만 바뀐다.** `DRAFT` → `PUBLISHED` → `ENDED`, `DRAFT` → `ENDED`. 행을 지우거나 내용을 고치지 않는다. 지우는 것은 보존이 지난 판매 버킷뿐이다.
9. **창 · 정리 · 맞춤은 순수 함수다.** `bucketsOf` · `windowOf` · `sweepCutoff` · `isVisible` · `recommend`는 I/O · 시계 · 난수를 직접 부르지 않는다. 같은 입력에 같은 순위 · 같은 맞춤상품이 나온다.
10. **맞춤상품은 그 회원의 것만 본다.** 구매 이력은 gateway가 넣은 `X-User-Id`로만 읽는다. 다른 회원의 이력은 순위(합계)로만 쓰이고 응답에 판매 수량을 싣지 않는다.

## 10. 마일스톤

| 마일스톤 | 목표 | 계획 |
|---|---|---|
| M4 | 콘솔의 메인 화면을 더미 백엔드로 먼저 만든다. 다섯 영역이 이 문서의 규칙대로 보인다 | [M4](../plan/M4-console.md) |
| M5 | `display-service`: 행사 · 기획전, 판매 집계, 순위, 맞춤상품. M1 뒤다 | [M5](../plan/M5-display.md) |

`catalog.product.published.v1`의 `categoryId`는 M1의 계약 단계에서 싣는다. `display`가 생기기 전에 나간 레코드에도 분류가 있게 하려는 것이다.

## 11. 하지 않는 것

- 조회수 · 찜 · 리뷰 · 장바구니 담기를 기준으로 한 순위. 기준은 결제된 판매 수량 하나다.
- 기계 학습 · 협업 필터링 추천. 맞춤상품은 §5.4의 규칙이다.
- 로그인하지 않은 방문자의 맞춤상품, 브라우저 · 기기 단위의 개인화.
- 분류별 순위 API, 순위의 오르내림 표시(지난 순위와의 차이), 순위의 페이지.
- 행사 · 기획전의 수정, 반복 일정, 대상 회원 나누기, 쿠폰 · 할인. 기획전의 상품은 가격을 바꾸지 않는다.
- 품절 상품을 순위 · 기획전에서 빼는 일. `display`는 재고를 모른다. 품절은 상품 상세와 주문 거절(F001 §8.2)이 알려 준다.
- 결제 후 취소 · 환불을 판매 수량에서 빼는 일. 결제 후 취소가 생기면(M2) 그 이벤트를 받아 빼는 규칙을 그때 정한다.
- 이미지 업로드 · 보관. 배너의 이미지는 주소 하나다 (F001 §11).
- `order.paid` · 기획전 생성에서 사본에 없는 상품을 만났을 때 `catalog`에 묻는 일, 사본과 `catalog`를 주기마다 맞춰 보는 일. `catalog`를 부르는 것은 처음 한 번의 사본 채우기뿐이다 (§5.5).
- Redis · 캐시. 집계는 PostgreSQL의 버킷 표다. 필요가 측정으로 확인되면 넣고 ADR에 적는다.
