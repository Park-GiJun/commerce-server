# ADR-0016. 감사 컬럼(`created_by` · `updated_at` · `updated_by`)은 사람이 바꾸는 표에만 두고, 값은 앱이 `Clock`과 `X-User-Id`로 채운다

- 상태: Accepted · 2026-12-13
- 관련: [F001 §3 · §5 · §6 · §9](../design/F001-core-commerce-loop.md), [F002 §5.1 · §6](../design/F002-display-main.md), [ADR-0003](0003-order-saga-and-data-ownership.md), [ADR-0004](0004-jwt-es256-gateway-verification.md), [ADR-0007](0007-flyway-container-outside-apps.md), `CLAUDE.md` "도메인 값 규칙"

## 맥락
- 관리자가 분류 · 상품을 만들고 고치는데 **누가 · 언제 고쳤는지** 남지 않는다. `category` · `product`에는 만든 시각(`created_at`)과 상태 시각(`deactivated_at` · `published_at`)만 있다. 분류 이름을 바꾸면 바뀐 시각도 바꾼 사람도 없다.
- gateway는 JWT를 검증하고 `X-User-Id`를 넣지만(ADR-0004), 그 헤더를 읽는 서비스 코드가 없다. 관리자 명령의 커맨드에 행위자가 없다.
- 표마다 바뀌는 방식이 다르다.
  - 사람(관리자 · 회원)의 요청으로 만들고 고치는 표: `category` · `product` · `app_user` · `cart_line`, 전시의 `promotion` · `exhibition`.
  - 이벤트를 받아 생기고 바뀌는 표: `stock_item` · `product_copy` · `payable_order` 등. 바꾼 "사람"이 없다.
  - 넣기만 하는 표: `*_event` · `outbox` · `processed_event` · `order_line` 등. 고치지 않는다.
  - 사가가 상태를 옮기는 표: `orders` · `reservation` · `payment` · `shipment`. 바뀐 이유는 흔적 표가 전이마다 한 줄씩 남긴다 (F001 §9-8).
- 시각은 앱이 `Clock`으로 정해 넣고 DB 기본값을 두지 않는다 (F001 §9-10, `created_at` · `published_at`이 이미 그렇다).
- `catalog`의 V1~V6은 로컬 dev와 홈서버에 적용됐고 행이 있다 (dev 시드 SQL). 적용한 V 파일은 고치지 않는다 (ADR-0007).

## 결정

### 어느 표에 두나
| 표의 종류 | 표 | 감사 컬럼 |
|---|---|---|
| 관리자 · 회원이 직접 만들고 고치는 표 | `category` · `product` · `app_user` · `cart_line` · `promotion` · `exhibition` | 넷을 모두 둔다 |
| 이벤트 소비로 생기고 바뀌는 표 | `stock_item` · `product_copy`(cart · order · display) · `payable_order` · `sales_bucket` · `member_purchase` · `product_copy_backfill` | 더하지 않는다. 이미 있는 시각(`payable_order.updated_at` · `product_copy.published_at` …)은 그대로 둔다 |
| 넣기만 하는 표 | `stock_event` · `order_event` · `shipment_event` · `outbox` · `processed_event` · `order_line` · `order_shortage` · `reservation_line` · `shipment_line` · `exhibition_product` | 두지 않는다 |
| 사가가 상태를 옮기는 표 | `orders` · `reservation` · `payment` · `shipment` | 두지 않는다. 흔적 표가 맡는다 |

- 기준은 "이 행을 사람의 요청이 직접 만들거나 고치는가"다. 새 표를 만들 때 이 기준으로 고른다. 모든 표에 일괄로 걸지 않는다.
- 이벤트로 바뀌는 표에 시각을 새로 더하지 않는 까닭: `stock_item`의 변경은 `stock_event`가 줄마다 시각과 함께 남기고, `product_copy`는 원본의 `published_at`을 갖고, `payable_order`는 `updated_at`이 이미 있다. 더 얻는 것이 없다.

### 이름과 값
- 감사 컬럼은 넷이다: `created_at` · `created_by` · `updated_at` · `updated_by`. `created_at`은 이미 있는 것을 그대로 쓴다.
- `_at`은 UTC 시각, `_by`는 **행위자**의 회원 ID(`UserId`, UUID 형식)다.
- 넷 다 NOT NULL이다. 행을 만들 때 `updated_at = created_at`, `updated_by = created_by`로 채운다. "고친 적이 없다"는 두 짝이 같다는 것으로 읽는다.
- 행을 고치는 모든 명령이 `updated_at` · `updated_by`를 그 명령의 시각 · 행위자로 바꾼다. 상태 전이도 고치는 것이다: 상품 공개는 `published_at`과 `updated_at`을 같은 시각으로, 분류 비활성화는 `deactivated_at`과 `updated_at`을 같은 시각으로 적는다.
- DB는 CHECK로 `updated_at >= created_at`만 지킨다. `_by`에 FK를 두지 않는다 (회원은 `commerce_user`에 있고 서비스는 남의 DB를 보지 않는다, F001 §4).
- `cart_line`은 만든 시각이 `added_at`이다. 이름을 바꾸지 않고 `created_at`의 자리로 쓴다. `updated_at`은 이미 있다. `created_by` · `updated_by` 둘을 더하고 값은 그 장바구니의 회원이다.
- `app_user`의 가입은 토큰 없이 온다. 행위자는 그 요청이 만든 회원 자신이다 (`created_by = updated_by = user_id`).

### 값을 채우는 경로
- **앱이 직접 싣는다.** WebAdapter가 `X-User-Id`를 읽어 `UserId`로 만들어 커맨드에 넣고, 핸들러가 `Clock`의 시각과 함께 모델에 담고, 표의 `assign()`이 쓴다. 감사 값은 다른 컬럼과 같은 길로 간다.
- DB의 `DEFAULT now()` · 트리거, 프레임워크의 자동 채움(리스너 · 인터셉터 · 코루틴 컨텍스트에서 꺼내기)을 쓰지 않는다.
- 관리자 명령 · 회원 명령의 요청에 `X-User-Id`가 없거나 `UserId`로 만들 수 없으면 400이다. gateway를 지난 요청에는 늘 있다.
- 감사 값은 서비스 안의 기록이다. **이벤트 페이로드와 API 응답에 싣지 않는다.** 사본에 퍼지지 않는다.

### 이미 있는 표와 행
- `catalog`는 새 V 파일로 `ALTER`한다. nullable로 더하고 → 있는 행을 채우고 → NOT NULL과 CHECK를 건다.
- 감사 컬럼이 생기기 전에 있던 행은 `updated_at = created_at`, `created_by = updated_by = 00000000-0000-0000-0000-000000000000`(nil UUID)으로 채운다. 이 값은 "행위자를 모른다"는 뜻이고 마이그레이션의 채우기와 dev 시드 SQL만 쓴다. 앱은 이 값을 넣지 않는다.
- 아직 만들지 않은 표(`app_user` · `cart_line` · `promotion` · `exhibition`)는 처음 만드는 V 파일에 넣는다.

## 대안
- **모든 표에 일괄로 붙인다**: 규칙이 한 줄이고 표를 만들 때 고민이 없다. 대신 이벤트로 바뀌는 표의 `_by`에는 넣을 사람이 없어 가짜 값(시스템 ID)이 대부분을 채우고, 넣기만 하는 표의 `updated_*`는 `created_*`와 늘 같다. 사가 표는 흔적 표와 같은 사실을 두 곳에 적는다. 값이 뜻을 갖지 않는 컬럼이 표마다 넷씩 는다.
- **`catalog`에 흔적 표(`category_event` · `product_event`)를 둔다**: 변경마다 한 줄이 남아 이전 값 · 이전 변경자까지 본다. 대신 표 · 마이그레이션 · 명령마다 쓰는 코드가 늘고, M1의 `catalog`는 고치는 일이 셋(이름 변경 · 비활성화 · 공개)뿐이다. 지금 필요한 것은 "마지막에 누가 · 언제"다. 이력이 필요해지면 감사 컬럼 위에 흔적 표를 더할 수 있다.
- **DB가 채운다(`DEFAULT now()` · `BEFORE UPDATE` 트리거)**: 앱이 빠뜨릴 수 없다. 대신 시각이 `Clock`이 아니라 DB의 시계가 되어 테스트에서 시각을 고정하지 못하고, 상태 시각(`published_at`)과 `updated_at`이 어긋난다. 행위자는 DB가 모르므로 `_by`는 어차피 앱이 넣어야 한다.
- **프레임워크가 채운다(요청 컨텍스트에서 행위자를 꺼내 저장 직전에 넣는다)**: 핸들러가 감사 값을 몰라도 된다. 대신 Exposed DSL에는 엔티티 리스너가 없어 직접 만들어야 하고, 코루틴 컨텍스트에 숨은 값이 생긴다. 리스너(Kafka)처럼 요청이 없는 길에서 빈 값이 조용히 들어갈 수 있다.
- **이름을 `modified_at` · `modified_by`로 한다**: 뜻은 같다. `cart_line` · `payable_order`에 `updated_at`이 이미 있어 같은 뜻에 이름이 둘이 된다.
- **`_by`를 nullable로 두고 고친 적이 없으면 NULL로 둔다**: "고친 적 없음"이 값으로 보인다. 대신 조회와 표 정의가 NULL을 다뤄야 하고 `updated_at`으로 정렬하려면 `COALESCE`가 붙는다.

## 결과
- **남는 것은 마지막 변경 한 번이다.** 이전 값과 이전 변경자는 덮인다. 무엇이 바뀌었는지도 남지 않는다. 변경 이력이 필요해지면 그 표의 흔적 표를 따로 둔다.
- 관리자 명령과 회원 명령의 커맨드에 행위자(`actorId`)가 생긴다. 이미 만든 `catalog`의 명령 넷(분류 생성 · 이름 변경 · 비활성화, 상품 등록)과 그 모델 · 표 정의 · 테스트가 바뀐다. 상품 공개는 처음부터 행위자를 싣고 만든다.
- 감사 컬럼이 없는 표의 관리자 행위는 행위자가 남지 않는다: 입고(`stock_event`의 `RECEIVE`), 출고 · 배송 완료(`shipment_event`). 판매자는 관리자 하나라(F001 §11) M1에서는 구별할 것이 없다. 관리자가 여럿이 되면 그 흔적 표에 행위자 컬럼을 더한다.
- `cart_line` · `app_user`의 `_by`는 늘 그 회원이라 정보가 늘지 않는다. 규칙을 표마다 갈라 적지 않으려는 값이다.
- dev 시드 SQL(`infra/seed/dev/generate.mjs`)이 감사 컬럼을 채워야 한다. 관리자 API로 넣는 `infra/seed/seed.sh`는 로그인한 관리자가 행위자로 남는다.
- 빠뜨림은 NOT NULL이 막는다. 고칠 때 `updated_*`를 바꾸지 않는 실수는 DB가 막지 못하므로 왕복 테스트와 핸들러 테스트가 본다.
