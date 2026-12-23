# M1. 핵심 루프: 상품 공개 → 장바구니 → 주문 → 재고 예약 → 결제 → 배송

> 상태: 진행 중 (00 · 01 · 02 · 03 · 10. 04 이후는 시작 전) · 작성: 2026-12-04 · 근거: [F001](../design/F001-core-commerce-loop.md) · [ADR-0003](../adr/0003-order-saga-and-data-ownership.md) · [ADR-0004](../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0005](../adr/0005-outbox-relay.md) · [ADR-0010](../adr/0010-read-replica-for-query-api.md). 선행: M0

## 목표

**관리자가 공개 · 입고한 상품을 회원이 장바구니에 담아 주문하고, 재고가 잡히고, 결제하고, 배송 완료까지 간다. 결제하지 않은 주문은 만료돼 재고가 풀린다. 모든 단계에서 F001 §9의 불변식이 테스트로 지켜진다.**

## 완료 기준 (DoD)

- [ ] 분류(대 → 중 → 소) 생성 → 소분류에 상품 등록 · 공개 → 입고 → 담기 → 주문 → `AWAITING_PAYMENT` → 결제 승인 → `PAID` → 출고 → `DELIVERED`가 gateway 경유로 한 바퀴 돈다.
- [ ] 비활성 분류 · 대 · 중분류에는 상품을 등록 · 공개할 수 없고, 대 · 중분류로 조회하면 아래 소분류의 공개 상품이 모두 나온다 (F001 §2 · §5.2).
- [ ] 상품 목록이 검색어 · 정렬 · 커서 페이지로 돌고 페이지 사이에 행이 겹치거나 빠지지 않는다. 대표 이미지가 상품 → 사본 → 장바구니 · 주문 줄까지 간다 (F001 §5.2 "상품 찾기" · §7).
- [ ] 재고가 모자란 주문은 `REJECTED`이고 재고 · 장바구니가 그대로다. 주문 상세가 모자란 상품(`shortages[]`)을 준다 (F001 §5.5).
- [ ] 재고가 잡힌 주문의 줄은 장바구니에서 비워지고, 접수 뒤에 다시 담거나 수량을 바꾼 줄은 남는다 (두 서비스의 시계 차이 밖에서, F001 §8.2).
- [ ] 결제 거절 뒤 다시 결제해 승인된다. 같은 주문에 승인은 하나뿐이다.
- [ ] 회원 취소와 결제 시한 만료가 재고를 풀고, `payment`가 `order.cancelled`를 받은 뒤의 결제는 409다. 취소가 커밋된 뒤 `payment`가 `order.cancelled`를 받기 전에 승인된 결제(늦은 승인)는 주문 상태를 바꾸지 않고 `order_event`(`PAYMENT_AFTER_CANCEL`)로 남는다 (F001 §8.3).
- [ ] 감사 쿼리: 결제가 `APPROVED`인데 주문이 `CANCELLED`인 주문의 집합이, `payment.approved`가 모두 소비되고 그 DLT가 비어 있을 때, `order_event`에 `PAYMENT_AFTER_CANCEL`이 있는 주문의 집합과 같다 (F001 §8.3). 환불은 M2다.
- [ ] 감사 쿼리: 상품마다 `available + reserved = Σ RECEIVE - Σ COMMIT`, `stock_event` 델타 합 = 현재 수량 (F001 §9-1).
- [ ] 같은 이벤트를 두 번 넣어도 수량 · 상태 · outbox 행 수가 그대로다 (서비스마다).
- [ ] DLT 건수를 지표로 센다: 홈서버에서 한 바퀴 도는 동안 kafka-exporter 지표(`topic=~"commerce\\..*\\.DLT"`)의 오프셋 합이 늘지 않는다 (F001 §7 DLT).
- [ ] 손으로 다시 넣기: 레코드 하나를 DLT로 보낸 뒤 원본 토픽에 같은 key · value로 다시 넣으면 그 주문이 끝까지 간다.

## 단계

| # | 파일 | 범위 | 서비스 |
|---|---|---|---|
| 00 | [M1/00-persistence-tables.md](M1/00-persistence-tables.md) | 표 정의: 마이그레이션 · Exposed `object` · 왕복 테스트 (catalog는 `product` · `category`) | 전부 |
| 01 | [M1/01-contracts-vo.md](M1/01-contracts-vo.md) | 공유 값 타입(`UserId`도 UUID 형식), 페이로드 11개(`order.confirmed`에 `placedAt`, `order.paid`의 줄에 `productName` · `imageUrl`), `EventIds` | contracts |
| 02 | [M1/02-user.md](M1/02-user.md) | 가입 · 로그인 · 토큰 (관리자 이메일), `GET /api/users/me`. 가입 이메일 중복 409, 로그인 실패 401 | user |
| 03 | [M1/03-catalog-inventory.md](M1/03-catalog-inventory.md) | 분류 생성 · 이름 변경 · 비활성화 · 조회, 상품 등록(분류 필수, `imageUrl` 선택) · 공개 · 상품 찾기(분류 · 검색어 · 정렬 · 커서 페이지, F001 §5.2) · 관리자의 상품 목록, 재고 행 · 입고 · 재고 조회(하나 · 여러 건, F001 §5.3). 아래 "03의 gateway · 경로 할 일" | catalog · inventory |
| 04 | M1/04-cart-order.md | 상품 사본(`image_url` 포함), 주문 줄의 `image_url`, 장바구니(`updated_at`, 공개되지 않은 상품 담기 404), 주문 접수(배송지 값 타입, 접수 시각 → 장바구니 조회, 금액 상한 초과 422), 주문 조회 · 주문 찾기(상태 · 커서 페이지, F001 §5.5) | cart · order |
| 05 | M1/05-reservation.md | 재고 예약 · 거절(`UNKNOWN_PRODUCT` · `OUT_OF_STOCK`의 `shortages[]`), `AWAITING_PAYMENT` · `REJECTED`(모자란 상품 `order_shortage` 저장 · 주문 상세에 `shortages[]`), `order.confirmed` 뒤 접수 시각으로 거른 장바구니 비우기 | inventory · order · cart |
| 06 | M1/06-payment.md | 결제 대상, 모의 PG, 결제 API · 결제 조회, `PAID`, `payment.declined` → `order_event`(`PAYMENT_DECLINED`), 재고 확정 | payment · order · inventory |
| 07 | M1/07-shipping.md | 배송 생성(배송 줄 사본) · 출고(송장 번호 형식) · 완료 · 배송 조회 · 관리자의 배송 목록(배송 줄, `READY`는 오래된 것부터), `SHIPPED` · `DELIVERED`, `delivered`가 `shipped`보다 먼저 올 때의 재시도 (F001 §7). 아래 "07의 공통 오류 처리 할 일" | shipping · order |
| 08 | M1/08-cancel-expire.md | 회원 취소, 만료 스캐너(주기 값과 설정 키를 정해 F001 §8.3에 적는다), 재고 해제, 결제 대상 닫기, `cancelled`가 `confirmed`보다 먼저 올 때의 재시도 (F001 §7), 늦은 승인 `PAYMENT_AFTER_CANCEL` | order · inventory · payment |
| 09 | M1/09-verify.md | 감사 쿼리(재고 총량, 늦은 승인), DLT 건수 확인 · 손으로 다시 넣기, 한 바퀴 확인 | 전부 |
| 10 | [M1/10-sync-stack.md](M1/10-sync-stack.md) | 서버를 동기 스택으로 옮긴다 ([ADR-0018](../adr/0018-synchronous-stack-mvc-jdbc-virtual-threads.md) · [ADR-0019](../adr/0019-openfeign-resilience4j-for-internal-queries.md)). **번호는 뒤지만 04보다 먼저 한다** (`cart` · `order` · `payment` · `shipping`의 업무 코드를 옮긴 방식으로 쓴다). gateway는 따로 옮긴다 | shared · 서비스 여덟 · platform |

단계 파일은 그 단계를 시작할 때 만든다. 진행 상황은 단계 파일에만 적는다. 각 단계는 그 서비스의 `<Svc>ErrorCode`, outbox relay · 멱등 소비 배선, 범위에 든 조회 API, `Idempotency-Key` 요청의 멱등 규칙(F001 §6 멱등 표)을 포함한다. F001 §6이 status만 정한 오류는 `<Svc>ErrorCode`를 만드는 단계에서 코드 이름을 짓고 F001 §6 오류 표에 더한다.

**03의 gateway · 경로 할 일** (코드가 문서를 따라와야 하는 것. 네 줄 가운데 첫 리스너의 DLT 줄만 남았다. 나머지 셋의 진행은 [03](M1/03-catalog-inventory.md) 단계 5 · 6 · 10)

- `platform/api-gateway`의 `SecurityConfig`: `GET /api/categories`를 `permitAll`에 둔다 (ADR-0004).
- `config-repo/api-gateway.yml`: catalog 라우트의 `Path`에 `/api/categories/**` · `/api/admin/categories/**`를 둔다.
- 첫 리스너(`inventory`의 `product.published`)를 만들 때 envelope 역직렬화 실패가 바로 DLT로 가게 한다 (F001 §7 DLT). 지금 `libs/shared`의 오류 처리는 `NonRetryableRecordException`만 재시도에서 빼고, `ContractJson.readEnvelope`의 Jackson 예외는 5번 재시도한 뒤 DLT로 간다. 읽기 실패를 `ContractViolationException`으로 감싼다.
- `CategoryAdminCommandWebAdapter`의 경로는 `/api/admin/categories`다 (F001 §6 관리자 API 표). `Admin` 어댑터의 경로는 `/api/admin`으로 시작해야 하고 `CatalogArchitectureTest`가 이것을 본다.

**상품 이미지 · 검색 · 정렬의 백엔드 할 일** (F001 §2 · §3 · §5.2 · §5.4 · §5.5 · §6 · §7. 코드가 문서를 따라와야 하는 것)

- 00 (표): `catalog`의 `product`에 `image_url`과 "상품 찾기" 인덱스 둘을 새 마이그레이션으로 더한다. `cart` · `order`의 `product_copy`와 `order_line`에 `image_url`을 넣는다. Exposed 표 정의와 왕복 테스트를 맞춘다.
- 01 (계약): `libs/contracts/vo`에 `ImageUrl`, `ProductPublishedV1`에 `imageUrl`(nullable)과 스냅샷. 필드가 없는 레코드를 `null`로 읽는 테스트.
- 03 (catalog): 상품 등록이 `imageUrl`을 받는다. `GET /api/products`가 `q` · `sort` · `size` · `cursor`를 받아 `items[]` · `nextCursor`를 준다. `ProductSort`는 `domain/product/enums`, 틀린 값은 400 `INVALID_REQUEST`. keyset 페이지와 `ILIKE` 이스케이프를 진짜 PostgreSQL로 테스트한다.
- 04 (cart · order): 사본 upsert가 `imageUrl`을 받고, 장바구니 조회 · 주문 줄 · 주문 조회가 `imageUrl`을 준다.

**주문 찾기 · 모자란 상품 · 배송지 규칙 · 관리자 목록의 백엔드 할 일** (F001 §2 · §3 · §5.2 · §5.5 · §5.7 · §6 · §8.2. 코드가 문서를 따라와야 하는 것)

- 00 (표): `order`에 `order_shortage`(PK (`order_id`, `product_id`), `requested > 0`, `available >= 0`)와 인덱스 `orders (user_id, placed_at DESC, order_id DESC)`를 새 마이그레이션으로 더한다. `catalog`에 `product (created_at DESC, product_id DESC)`, `shipping`에 `shipment (created_at DESC, shipment_id DESC)`를 더한다. `orders` · `shipment`의 배송지 칸 길이를 받는 사람 50 · 연락처 13 · 주소 200에 맞춘다. Exposed 표 정의와 왕복 테스트(`OrderShortageTableTest`)를 맞춘다.
- 01 (계약): `libs/contracts/vo`에 `RecipientName`(trim 뒤 1~50자) · `RecipientPhone`(숫자와 하이픈만 9~13자) · `Address`(trim 뒤 1~200자). `OrderPaidV1`의 배송지 필드가 이 값 타입을 쓴다 (JSON은 문자열 그대로).
- 03 (catalog): `GET /api/admin/products?status=&size=&cursor=`를 `ProductAdminQueryWebAdapter`로 연다. `created_at` 내림차순 keyset, 틀린 `status` · `size` · `cursor`는 400 `INVALID_REQUEST`.
- 04 (order): 주문 접수가 배송지를 값 타입으로 만들고 어긋나면 400이다. `GET /api/orders`가 `status` · `size`(1~50, 기본 20) · `cursor`를 받아 접수 시각 내림차순으로 `items[]` · `nextCursor`를 준다. keyset 페이지를 진짜 PostgreSQL로 테스트한다.
- 05 (order): `reservation.rejected`를 받은 전이와 같은 트랜잭션에 `shortages[]`를 `order_shortage`에 넣고, `GET /api/orders/{orderId}`가 `shortages[]`를 준다. 같은 이벤트를 두 번 넣어도 행 수가 그대로다.
- 07 (shipping): `GET /api/admin/shipments?status=&size=&cursor=`를 `ShipmentAdminQueryWebAdapter`로 연다. 모든 회원의 배송, `created_at` 내림차순 keyset. `ShippingArchitectureTest`가 이름 · 경로(`/api/admin`) · query UseCase 의존을 본다.
- gateway: `/api/admin/products/**` · `/api/admin/shipments/**` 라우트가 `GET`도 넘기는지 확인한다. 관리자 목록 둘은 `query { }`로 읽는다 (ADR-0010의 "조회 엔드포인트별 연결" 표).

**배송 줄 · 재고 여러 건 조회 · 길이 규칙 · 배송 목록 순서의 백엔드 할 일** (F001 §2 · §3 · §5.2 · §5.3 · §5.7 · §6 · §7 · §8.2. 코드가 문서를 따라와야 하는 것)

- 00 (표): `shipping`에 `shipment_line`(PK (`shipment_id`, `line_no`), (`shipment_id`, `product_id`) UNIQUE, `quantity > 0`, `image_url` nullable)과 `tracking_no`의 형식 CHECK(`^[A-Z0-9-]{1,30}$`)를 넣는다. `catalog`에 새 마이그레이션으로 `category.name` 30자 · `product.name` 100자 · `product.description` 1,000자의 `char_length` CHECK를 더한다 (적용한 V 파일은 고치지 않는다. `category.name`의 칸은 `VARCHAR(50)` 그대로 두고 CHECK로 좁힌다). 왕복 테스트 `ShipmentLineTableTest`.
- 01 (계약): `OrderPaidV1.lines[]`의 줄에 `productName` · `imageUrl`(nullable)을 더하고 스냅샷을 고친다. `OrderPlacedV1.lines[]`(`OrderLineItem`)는 그대로다. 두 페이로드의 줄 타입이 갈린다.
- 03 (catalog): `CategoryName`(trim 뒤 1~30자) · `ProductName`(trim 뒤 1~100자) · `ProductDescription`(trim 뒤 0~1,000자)을 `domain/<agg>/vo`에 둔다. 어긋나면 400 `INVALID_REQUEST`.
- 03 (inventory): `GET /api/admin/inventory?productIds=`를 `StockItemAdminQueryWebAdapter`에 더한다. 1~50개, 중복은 한 번, `product_id` 오름차순, 재고 행이 없는 상품은 싣지 않는다. 틀린 값은 400 `INVALID_REQUEST`. `query { }`로 읽는다.
- 06 (order): `order.order.paid.v1`을 낼 때 `order_line`의 상품 이름 · 대표 이미지를 `lines[]`에 싣는다.
- 07 (shipping): `order.paid`를 받아 `shipment`와 `shipment_line`을 한 트랜잭션에 만든다. 같은 이벤트를 두 번 넣어도 줄 수가 그대로다. 출고가 `TrackingNo`(`domain/shipment/vo`)로 송장 번호를 검증한다. `GET /api/admin/shipments`가 행마다 `lines[]`를 주고, `status=READY`이면 `created_at` 오름차순, 그 밖에는 내림차순이다. 두 방향의 keyset 페이지를 진짜 PostgreSQL로 테스트한다.
- gateway: inventory 라우트가 `GET /api/admin/inventory`(경로 끝에 ID가 없는 꼴)도 넘기는지 확인한다.

**상품 이미지 올리기의 백엔드 할 일** (F001 §2 · §5.2 "상품 이미지 올리기" · §6, [ADR-0013](../adr/0013-product-image-upload-object-storage.md). 코드가 문서를 따라와야 하는 것. 저장소 · 스크립트 · nginx는 준비돼 있다: [infra/storage/README.md](../../infra/storage/README.md))

- 버전 카탈로그: `gradle/libs.versions.toml`에 AWS SDK for Java 2.x의 `s3`(BOM으로 버전을 한 곳에서). `catalog-service`만 의존한다.
- 03 (catalog, domain): 형식 판정 순수 함수(앞머리 서명 → JPEG · PNG · WebP, 아니면 없음)와 크기 규칙(1~2,097,152바이트), 키 만들기(`uploads/<UUID>.<확장자>`, UUID는 인자로 받는다). 값 타입은 `domain/product/vo`. 서명 · 경계값 테스트.
- 03 (catalog, application): 인바운드 `UploadProductImageUseCase`(command), 아웃바운드 `ProductImageStoragePort`(`port/outbound/storage`, `fun put(key, contentType, bytes)`). 핸들러는 트랜잭션을 열지 않는다 (DB를 쓰지 않는다).
- 03 (catalog, infrastructure): `ProductAdminCommandWebAdapter`에 `POST /api/admin/products/images`(`MultipartFile`). 2MiB를 넘는 순간 읽기를 멈춘다. 어댑터 `outbound/storage`는 `S3Client`(경로 방식 주소, 리전 `garage`, timeout 명시)이고 실패는 503 `IMAGE_STORAGE_UNAVAILABLE`로 바꾼다.
- 03 (catalog, 오류): `CatalogErrorCode`에 `IMAGE_TYPE_NOT_SUPPORTED` · `IMAGE_TOO_LARGE`(Unprocessable) · `IMAGE_STORAGE_UNAVAILABLE`(Unavailable).
- 설정: `config-repo/catalog-service.yml`에 `commerce.image-storage`(`endpoint: ${IMAGE_STORAGE_ENDPOINT}` · `access-key: ${IMAGE_STORAGE_ACCESS_KEY}` · `secret-key: ${IMAGE_STORAGE_SECRET_KEY}`, 버킷 `commerce-images` · 리전 `garage`는 값 그대로)와 multipart 한도. 시크릿에 fallback을 두지 않는다. `deploy/docker-compose.yml`의 `catalog-service`에 env 셋을 더한다 (infra/storage/README.md).
- gateway: `/api/admin/products/**` 라우트가 multipart `POST`를 그대로 넘기는지, 본문을 메모리에 올리지 않는지 확인한다.
- 테스트: 판정 · 키는 단위 테스트. 저장소 어댑터는 로컬 dev의 Garage(`./dev up`, `http://localhost:19640`)에 올리고 웹 엔드포인트로 다시 읽는다. `CatalogArchitectureTest`에 `storage` 포트 · 어댑터의 자리를 더한다.
- Garage가 AWS SDK의 기본 체크섬 설정을 받는지 처음 붙일 때 확인한다. 거절하면 `requestChecksumCalculation`을 `WHEN_REQUIRED`로 둔다.

**전시(F002)가 M1의 계약에 얹는 것** (F001 §3 · §7. `display-service`는 M5지만, 그 전에 나간 레코드에도 분류가 있게 한다. 둘 다 끝났다: [01](M1/01-contracts-vo.md) 단계 7, [03](M1/03-catalog-inventory.md) 단계 6)

- 01 (계약): `CategoryId`를 `libs/contracts/vo`에 둔다 (`^C[0-9]{4,9}$`). `ProductPublishedV1`에 `categoryId`(nullable)와 스냅샷. 필드가 없는 레코드를 `null`로 읽는 테스트.
- 03 (catalog): 공개 때 outbox 페이로드에 상품의 소분류 ID를 싣는다. `inventory` · `cart` · `order`는 이 필드를 읽지 않는다.

**07의 공통 오류 처리 할 일**

- `libs/shared`의 Kafka 오류 처리(`CommerceKafkaAutoConfiguration` · `KafkaRecordFailures`)에 "앞 단계 전" 분류를 더한다 (F001 §7 "토픽 사이의 순서"). 지금은 인프라 장애만 끝없이 재시도하고, 그 밖의 예외는 5번 재시도한 뒤 DLT로 간다. "앞 단계 전"은 DLT로 보내지 않고 ack 없이 재시도해야 한다.
- 재시도 로그의 문구를 "인프라 장애"와 "앞 단계 전"으로 구별한다.
- 이 분류는 07(`delivered` ↔ `shipped`)에서 처음 쓰고 08(`cancelled` ↔ `confirmed`)에서 다시 쓴다.

## 진행 순서: 흐름을 따라 한 바퀴씩

흐름의 한 칸을 끝까지(발행 → 소비 → 다음 이벤트) 돌아가게 만든 뒤 다음 칸으로 간다. 서비스 하나를 다 만들고 다음 서비스로 가지 않는다.

| 순서 | 흐름의 칸 | 단계 | 이 칸이 끝나면 보이는 것 |
|---|---|---|---|
| 1 | 계약 | 01 | 모든 서비스가 페이로드를 import한다 |
| 2 | 가입 · 로그인 | 02 | 토큰으로 gateway를 지나 `X-User-Id`가 서비스에 닿는다. 관리자 토큰은 `/api/admin/**`을 지나고, 회원 토큰은 `/api/admin/products`에서 403 (M0-01 단계 9에서 옮겨 온 확인) |
| 3 | 분류 → 상품 공개 → `product.published` → 재고 행 · 입고 | 03 | `GET /api/categories` · `GET /api/products?categoryId=`, 관리자가 입고 |
| 4 | `product.published` → 사본, 담기, 주문 접수 → `order.placed` | 04 | `POST /api/orders` 202 `PENDING` |
| 5 | `order.placed` → 예약 → `reserved` / `rejected` → 주문 상태 → `order.confirmed` → 장바구니 | 05 | 주문이 `AWAITING_PAYMENT` · `REJECTED` |
| 6 | `order.confirmed` → 결제 대상 → 결제 → `approved` → `PAID` → `order.paid` → 확정 | 06 | 결제가 승인되고 재고가 팔린다 |
| 7 | `order.paid` → 배송 → `shipped` · `delivered` → 주문 상태 | 07 | 주문이 `DELIVERED` |
| 8 | 취소 · 만료 → `order.cancelled` → 해제 · 닫기 | 08 | 결제하지 않은 주문의 재고가 돌아온다 |
| 9 | 확인 | 09 | DoD |

## 먼저 정할 설계 (코드보다 문서)

남은 것이 없다. F001 · ADR-0003은 `Accepted`다. 장바구니는 `order.confirmed` 뒤에 접수 시각으로 걸러 비운다 (F001 §8.2).

## 알려진 남은 일

단계의 체크박스에 들어 있지 않은 것을 모아 둔다. 끝나면 지운다. 전시 쪽은 [M5 "알려진 남은 일"](M5-display.md)이다.

**운영 (홈서버)**

- 운영의 상품 144개는 SQL(`infra/seed/dev/catalog.sql`)로 넣었다. `product.published`가 나간 적이 없어 `inventory`의 재고 행과 `cart` · `order`의 상품 사본이 없다. 03의 inventory와 04가 운영에 올라가기 전에 그 행을 지우고 `infra/seed/seed.sh`로 다시 넣는다 ([infra/seed/dev/README.md](../../infra/seed/dev/README.md)).
- 이미지 저장소(`commerce-images`)에 옛 가게(컴퓨터 주변기기 · 부품)의 상품 그림 91장 · 배너 3장이 남아 있다. 저장소의 파일은 [M4-12](M4/12-takt-lineup.md)에서 지웠지만 올려 둔 객체는 지우지 않았다. 가리키는 상품 · 배너는 없다.
- 홈서버 `commerce_user`에 `V2__app_user.sql`을 적용하는 일은 user-service를 배포하기 전이다 ([02](M1/02-user.md) 단계 1).

**로그인(02)이 gateway에 연결되면 바꿀 것**

- 콘솔의 로그인 · 토큰 · 관리자 화면: [M4-06](M4/06-gateway.md) 단계 5 · 7. 전시의 관리자 화면은 [M5-10](M5/10-verify.md) 단계 6.
- 전시의 시드 스크립트 `infra/seed/display.sh`를 서비스 직접 호출에서 gateway + 관리자 토큰으로 바꾼다 ([M5-10](M5/10-verify.md) 단계 6, [infra/seed/README.md](../../infra/seed/README.md) "display.sh").
- 콘솔 고객 지원의 글 셋(가입 안내, 다른 기기의 주문 내역, 브라우저 저장 공지)을 고치거나 뺀다 ([M4-14](M4/14-support-pages.md) 기록).
- 운영에서 관리자 API를 gateway 경유로 확인한다 ([02](M1/02-user.md) "이어지는 일").

**정하지 않은 것**

- 72바이트를 넘는 비밀번호(BCrypt와 ASCII가 아닌 글자)를 거절할지 그대로 해시할지 ([02](M1/02-user.md) "구현 때 정할 것"). 정하면 F001 §3 · §5.1에 적는다.

## M1에서 하지 않는 것

- 결제 후 취소 · 환불, 늦은 승인의 환불 — M2
- 회원당 결제 대기 주문 수 상한, `PENDING` 타임아웃, DLT 재처리 도구 · 경보 — M2 (F001 §12)
- 가격 변경 · 판매 중지 — M2
- 상품 수정(분류 변경 포함) — M2
- 분류 이동 · 재활성화 · 정렬 순서 — 없다 (F001 §5.2)
- 상품 옵션 · 쿠폰 — M3
- Redis · 캐시 — 필요가 측정되면
