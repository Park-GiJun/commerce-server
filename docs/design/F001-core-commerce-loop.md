# F001. 모의 커머스 핵심 루프

- 상태: Accepted · 2026-12-07
- 관련: [ADR-0002](../adr/0002-discovery-and-config-server.md) · [ADR-0003](../adr/0003-order-saga-and-data-ownership.md) · [ADR-0004](../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0005](../adr/0005-outbox-relay.md) · [ADR-0006](../adr/0006-api-version-by-header.md) · [ADR-0008](../adr/0008-kafka-topic-and-group-prefix.md) · [ADR-0010](../adr/0010-read-replica-for-query-api.md) · [ADR-0013](../adr/0013-product-image-upload-object-storage.md) · [ADR-0012](../adr/0012-display-service.md) · [ADR-0015](../adr/0015-shared-api-contract-source.md) · [ADR-0016](../adr/0016-audit-columns-on-human-edited-tables.md) · [F002](F002-display-main.md) · [M1](../plan/M1-core-loop.md)
- 목차: [1 요약](#1-한-줄-요약) · [2 판매 규칙](#2-판매-규칙) · [3 용어](#3-용어) · [4 서비스 경계](#4-서비스-경계) · [5 데이터](#5-데이터) · [6 API](#6-진입점-api-gateway-뒤) · [7 이벤트 계약](#7-이벤트-계약) · [8 흐름](#8-흐름) · [9 불변식](#9-정합성-불변식) · [10 마일스톤](#10-마일스톤) · [11 하지 않는 것](#11-하지-않는-것) · [12 M2로 미룬 것](#12-m2로-미룬-것)

## 1. 한 줄 요약

관리자가 분류를 만들고 상품을 소분류에 등록해 공개하고 재고를 입고한다. 회원은 장바구니에 담아 주문하고, 재고가 잡히면 결제 시한 안에 결제하고, 결제되면 배송이 시작돼 배송 완료로 끝난다. 결제하지 않으면 시한이 지나 주문이 만료되고 잡아 둔 재고가 풀린다.

- 재고 · 주문 · 결제 · 배송은 내 서비스가 소유한다. 실제 PG · 택배사에 요청을 보내지 않는다. 결제 승인은 모의 PG 규칙(§2)이 정한다.
- 서비스 사이의 상태 변경은 Kafka 이벤트로만 한다. 동기 HTTP는 조회에만 쓴다 (ADR-0003).
- 이 문서가 경계 · 데이터 · 이벤트 계약 · 불변식의 정본이다. 코드와 어긋나면 이 문서를 먼저 고친다.

## 2. 판매 규칙

| 항목 | 정한 것 |
|---|---|
| 회원 | 이메일과 비밀번호로 가입하고 로그인해 접근 토큰을 받는다. 이메일은 앞뒤 공백을 지우고 소문자로 바꾼 값이 회원마다 하나다. 비밀번호는 8자 이상, UTF-8로 72바이트 이하이고 해시만 보관한다. 역할(`USER` · `ADMIN`)은 가입 때 한 번 정한다 (§5.1). 가입은 토큰을 주지 않는다. 로그인은 따로 한다 |
| 상품 | 관리자가 `catalog`에 등록(`DRAFT`)하고 공개(`PUBLISHED`)한다. 상품 하나가 판매 단위 하나다 (옵션 · SKU 없음, M3). 상품은 등록 때 활성 소분류 하나에 붙고, M1에서는 분류를 바꾸지 않는다 (상품 수정은 M2). 이름은 1~100자, 설명은 0~1,000자다 (둘 다 앞뒤 공백을 지운 뒤) |
| 분류 | 대분류 · 중분류 · 소분류 세 단계의 나무다. 관리자가 만들고, 이름을 바꾸고, 비활성화한다. 지우지 않는다. 이름은 1~30자다 (앞뒤 공백을 지운 뒤). 상품은 **활성 소분류에만** 등록 · 공개된다. 대 · 중분류로 조회하면 그 아래 소분류의 상품이 모두 나온다 |
| 분류 비활성화 | 아래 분류가 모두 비활성일 때만 된다 (아래에서 위로). 이미 공개된 상품은 분류가 비활성이 돼도 판매 상태가 그대로다 (판매 중지는 M2). 공개 조회의 분류 목록 · 분류 필터에서 비활성 분류는 없는 것과 같다 |
| 상품 이미지 | 상품마다 대표 이미지가 많아야 하나다. 관리자가 등록 때 이미지의 주소(URL)를 넣고, 넣지 않을 수 있다. 주소는 파일을 올려 받은 것이거나 밖의 것이다. 올리는 파일은 JPEG · PNG · WebP, 2MiB(2,097,152바이트)까지이고 받은 그대로 보관한다 (§5.2 "상품 이미지 올리기", [ADR-0013](../adr/0013-product-image-upload-object-storage.md)). M1에는 바꾸는 API가 없다 (상품 수정은 M2) |
| 상품 찾기 | 공개된 상품을 분류 · 검색어 · 정렬로 찾는다. 검색어는 상품명의 부분 일치이고 분류와 함께 쓸 수 있다. 정렬은 최신순(기본) · 낮은 가격순 · 높은 가격순이다. 목록은 페이지로 끊어 준다 (§5.2 "상품 찾기") |
| 가격 | 원(KRW) 정수. 공개 때 정한 값이고 M1에는 바꾸는 API가 없다 (가격 변경은 M2) |
| 재고 | 상품마다 `inventory`가 가진다. 공개되면 0으로 생기고, 관리자가 입고해 늘린다. 한 번의 입고는 1개 이상이다 |
| 장바구니 | 회원마다 하나. 상품당 한 줄, 수량 1~99, 20줄 이하. 공개된 상품만 담는다. 주문의 재고가 잡히면 주문한 줄 가운데 접수 뒤 바뀌지 않은 것이 비워지고, 거절된 주문은 장바구니가 그대로 남는다 (§8.2) |
| 주문 | 장바구니 전체를 한 번에 주문한다. 한 주문은 1~20줄. 주문 때 배송지(받는 사람 · 연락처 · 주소)를 받는다 |
| 배송지 | 받는 사람은 1~50자, 주소는 1~200자다 (앞뒤 공백을 지운 뒤). 연락처는 숫자와 하이픈(`-`)만 9~13자다. 셋 다 있어야 하고, 어긋나면 주문 접수가 400이다 (§3 · §6). 실제로 있는 주소 · 번호인지는 보지 않는다 (§11) |
| 가격 고정 | 주문 줄의 단가는 주문을 받은 순간 `order`가 가진 상품 사본의 가격이다. 그 뒤 바뀌지 않는다 |
| 배송비 | 상품 금액 합이 50,000원 이상이면 0원, 아니면 3,000원 |
| 재고 예약 | 주문을 받으면 줄마다 재고를 잡는다. 한 줄이라도 모자라면 주문 전체를 거절한다 (일부 예약 없음). 거절된 주문은 어느 상품이 얼마나 모자랐는지를 함께 보여 준다 (§5.5 "모자란 상품") |
| 결제 시한 | 재고가 잡힌 때부터 30분. 시한이 지나면 주문이 만료되고 재고가 풀린다 |
| 결제 | 카드 한 가지. 같은 주문에 승인된 결제는 많아야 하나다. 거절되면 시한 안에서 다시 결제할 수 있다 |
| 모의 PG | 카드 번호 16자리. 끝 네 자리가 `0000`이면 `INSUFFICIENT_FUNDS`, `9999`면 `CARD_EXPIRED`로 거절하고, 나머지는 승인한다. 카드 번호는 끝 네 자리만 저장한다 |
| 취소 | M1은 결제 전(`AWAITING_PAYMENT`)에만 회원이 취소한다. 결제 후 취소 · 환불은 M2 |
| 주문 찾기 | 회원은 자기 주문을 최근 접수한 것부터 페이지로 끊어 보고, 상태로 좁힌다 (§5.5 "주문 찾기") |
| 배송 | 결제되면 배송 준비(`READY`)가 생긴다. 관리자가 송장 번호로 출고(`SHIPPED`)하고, 배송 완료(`DELIVERED`)를 찍는다. 송장 번호는 영문 대문자 · 숫자 · 하이픈(`-`)만 1~30자다. 실제로 있는 송장인지는 보지 않는다 (§11) |
| 관리자 목록 | 관리자는 공개 전(`DRAFT`)을 포함한 상품 목록과 모든 회원의 배송 목록을 상태로 좁혀 페이지로 본다. 공개할 상품과 출고 · 배송 완료할 배송을 여기서 고른다. 배송 목록의 행은 무엇을 보내는지(주문 줄의 상품 · 수량)를 함께 보여 준다 (§5.2 "관리자의 상품 목록" · §5.7 "관리자의 배송 목록") |
| 관리자의 재고 조회 | 관리자는 상품 하나의 재고를 보거나, 상품 여러 개(50개 이하)의 재고를 한 번에 본다 (§5.3 "재고 여러 건 조회") |
| 수수료 · 세금 · 쿠폰 | 없다 |

**값 표현**

- 금액 · 수량은 `Long` 하나를 감싼 값 타입(`Money` · `Quantity`, §3)으로 다룬다. 단위는 원과 개다. 부동소수점은 쓰지 않는다. JSON · DB에서는 정수다.
- 줄 금액은 `Money × Quantity → Money`로 계산하고 안에서 `Math.multiplyExact`를 쓴다. 계산이 넘치거나 결제 금액이 주문 금액 상한(`10^11`원)을 넘으면 주문 접수가 422다 (§6).
- 시각은 UTC `Instant`. 결제 시한 판정은 `Clock`을 주입받는다.

## 3. 용어

이름을 새로 지을 때는 이 표를 먼저 본다. 없으면 여기에 먼저 더한다.

| 용어 | 영문 (코드) | 뜻 |
|---|---|---|
| 회원 | `user` | 가입한 사람. 역할은 `USER` 또는 `ADMIN` |
| 가입 | `sign up` (`signup`) | 이메일 · 비밀번호로 회원을 만드는 일. 토큰 없이 온다 (§6) |
| 로그인 | `login` | 이메일 · 비밀번호를 맞춰 보고 접근 토큰을 받는 일. 아무것도 바꾸지 않는다 |
| 이메일 | `email` (`Email`) | 회원을 가리키는 로그인 이름. 앞뒤 공백을 지우고 소문자로 바꾼 값이다. `@`가 하나이고 그 앞뒤가 비지 않으며 공백이 없고 254자 이하다. 점(`.`)이 있는지 같은 더 좁은 형식은 보지 않는다 |
| 비밀번호 | `password` (`RawPassword`) | 가입 · 로그인 요청에 실려 오는 평문. 8자 이상이고 UTF-8로 72바이트 이하다 (영문 · 숫자는 72자, 한글은 24자까지). 문자 종류의 조건은 없다. 앞뒤 공백을 지우지 않는다. 저장하지 않고 로그에 남기지 않는다 |
| 비밀번호 해시 | `password_hash` (`PasswordHash`) | 비밀번호를 BCrypt로 해시한 값. `user`가 보관하는 것은 이것뿐이다. 응답 · 이벤트 · 로그에 싣지 않는다 (§5.1) |
| 역할 | `role` (`UserRole`) | `USER` · `ADMIN`. 가입 때 한 번 정한다. 토큰의 `scope`는 역할에서 만든다: `USER` → `USER`, `ADMIN` → `USER ADMIN` (ADR-0004) |
| 접근 토큰 | `access token` (`accessToken`) | 로그인이 주는 ES256 JWT. 수명 30분, 갱신 토큰은 없다 (ADR-0004) |
| 상품 | `product` | 판매 단위. `catalog`가 소유한다 |
| 공개 | `publish` | `DRAFT` → `PUBLISHED`. 공개돼야 담기 · 주문 · 입고가 된다 |
| 분류 | `category` | 상품을 묶는 나무의 마디 하나. `catalog`가 소유한다. 상태는 `ACTIVE` · `INACTIVE` |
| 분류 이름 | `name` (`CategoryName`) | 분류를 부르는 글자. 앞뒤 공백을 지운 뒤 1~30자 |
| 상품 이름 | `name` (`ProductName`) | 상품을 부르는 글자. 앞뒤 공백을 지운 뒤 1~100자. 검색어가 보는 값이다 (§5.2) |
| 상품 설명 | `description` (`ProductDescription`) | 상품을 풀어 쓴 글. 앞뒤 공백을 지운 뒤 0~1,000자. 비어 있을 수 있다 |
| 깊이 | `depth` | 분류의 단계. 대분류 1, 중분류 2, 소분류 3 |
| 대분류 | `category` (`depth = 1`) | 맨 위 분류. 상위 분류가 없다 |
| 중분류 | `category` (`depth = 2`) | 대분류 아래의 분류 |
| 소분류 | `category` (`depth = 3`) | 중분류 아래의 분류. 상품이 붙는 유일한 단계다. 아래 분류가 없다 |
| 상위 분류 | `parent` (`parent_id`) | 바로 위 단계의 분류. 깊이가 자기보다 하나 작다 |
| 비활성화 | `deactivate` | `ACTIVE` → `INACTIVE`. 새 상품을 받지 않고 공개 조회에서 빠진다. 되돌리지 않는다 (M1) |
| 대표 이미지 | `image_url` (`imageUrl`) | 상품을 보여 줄 이미지 한 장의 주소. 없을 수 있다. `catalog`가 소유하고 사본 · 주문 줄에 퍼진다 |
| 이미지 올리기 | `image upload` | 관리자가 대표 이미지 파일을 `catalog`에 보내 오브젝트 저장소에 넣고 주소를 받는 일. 상품 등록과 따로다 (§5.2) |
| 검색어 | `q` | 상품 목록을 상품명으로 좁히는 글자. 부분 일치다 (§5.2) |
| 정렬 | `sort` (`ProductSort`) | 상품 목록의 순서. `LATEST` · `PRICE_ASC` · `PRICE_DESC` |
| 커서 | `cursor` (`nextCursor`) | 목록의 다음 페이지가 시작하는 자리를 가리키는 값. 서버가 만들고 클라이언트는 뜻을 풀지 않고 그대로 돌려보낸다 |
| 페이지 크기 | `size` | 한 번에 받는 목록의 행 수 |
| 사본 | `product_copy` | 다른 서비스가 이벤트로 받아 둔 상품 값. 원본을 고치지 않는다 |
| 멱등 키 | `Idempotency-Key` (`idempotency_key`, `IdempotencyKey`) | 같은 쓰기 요청의 재시도를 한 번으로 묶는 값. 클라이언트가 헤더로 보낸다 (§6). 영문 · 숫자 · 하이픈(`-`) · 밑줄(`_`)만 1~64자 |
| 재고 | `stock_item` | 상품 하나의 수량. `available_quantity` + `reserved_quantity` |
| 가용 재고 | `available_quantity` | 지금 주문에 잡을 수 있는 수량 |
| 예약 재고 | `reserved_quantity` | 주문에 잡혀 결제를 기다리는 수량 |
| 입고 | `receive` | 관리자가 가용 재고를 늘린다. 총량이 는다 |
| 입고 수량 | `quantity` (`Quantity`) | 한 번의 입고로 늘리는 수량. 1개 이상이고 상한은 없다. 따로 값 타입을 두지 않고 `receive`가 지킨다 (§5.3) |
| 예약 | `reservation` · `reserve` | 주문 하나에 잡은 재고. 가용 → 예약 이동 |
| 확정 | `commit` | 결제된 주문의 예약 재고를 판매로 뺀다. 총량이 준다 |
| 해제 | `release` | 취소 · 만료된 주문의 예약 재고를 가용으로 돌린다 |
| 장바구니 줄 | `cart_line` | 회원 · 상품 · 수량 |
| 주문 | `order` | 회원의 구매 요청 하나. 상태는 §5.5 |
| 접수 | `place` | 주문을 `PENDING`으로 만드는 일. 재고는 아직 잡히지 않았다 |
| 접수 시각 | `placed_at` (`placedAt`) | `order`가 주문 접수를 시작하며 `Clock`에서 잡은 시각. 장바구니를 읽기 전이다 (§8.2) |
| 거절 (재고) | `reject` | 재고가 모자라거나 `inventory`가 그 상품을 아직 몰라 예약을 받지 않는 일. 주문은 `REJECTED`가 된다 |
| 모자란 상품 | `shortage` (`shortages[]`, `order_shortage`) | 거절된 주문에서 예약하지 못한 줄 하나. 상품 · 요청 수량(`requested`) · 거절한 때의 가용 재고(`available`). `inventory`가 판정해 이벤트에 싣고 `order`가 사본으로 가진다 (§5.5) |
| 결제 대기 | `confirm` | 재고가 잡혀 주문이 `AWAITING_PAYMENT`가 되는 일. `order.confirmed`로 알린다. 도메인 용어 "확정"은 `commit`에만 쓴다 |
| 취소 | `cancel` | 결제 전 주문을 `CANCELLED`로 끝내는 일. 회원 요청 또는 만료 |
| 배송지 | `recipient_name` · `recipient_phone` · `address` | 받는 사람 · 연락처 · 주소. 주문 때 받는다. 값 타입은 `RecipientName` · `RecipientPhone` · `Address`다 |
| 주문 줄 | `order_line` | 주문의 상품 · 단가 · 수량 · 줄 금액 |
| 상품 금액 | `items_amount` | 줄 금액의 합 |
| 배송비 | `shipping_fee` | §2 규칙으로 정한 금액 |
| 결제 금액 | `total_amount` | `items_amount + shipping_fee` |
| 결제 시한 | `payment_deadline` | 재고가 잡힌 시각 + 30분 |
| 만료 | `expire` | 결제 시한이 지나 `order`가 주문을 취소하는 일 |
| 만료 스캐너 | `expiry scanner` | `order` 안에서 주기마다 돌며 시한 + 유예가 지난 결제 대기 주문을 만료시키는 작업 (§8.3) |
| 유예 | `expiry-grace` | 결제 시한이 지난 뒤 만료시키기 전에 더 기다리는 시간. 5분 (§8.3) |
| 결제 대상 | `payable_order` | `payment`가 받아 둔 "결제해도 되는 주문"의 사본 |
| 결제 | `payment` | 결제 시도 하나. `APPROVED` 또는 `DECLINED` |
| 승인 | `approve` | 모의 PG가 결제를 받아들이는 일. 주문마다 많아야 한 번 |
| 늦은 승인 | `PAYMENT_AFTER_CANCEL` | 취소 · 만료된 주문에 온 결제 승인. M1의 알려진 예외다 (§8.3) |
| 거절 (결제) | `decline` | 모의 PG가 결제를 받아들이지 않는 일. 오류가 아니고 다시 결제할 수 있다 |
| 배송 | `shipment` | 결제된 주문 하나의 배송 |
| 출고 | `ship` | `READY` → `SHIPPED`. 송장 번호가 붙는다 |
| 송장 번호 | `tracking_no` (`trackingNo`, `TrackingNo`) | 출고 때 관리자가 넣는 값. 영문 대문자(`A`~`Z`) · 숫자 · 하이픈(`-`)만 1~30자 |
| 배송 줄 | `shipment_line` (`lines[]`) | 배송 하나가 보내는 상품 · 수량. `order.order.paid.v1`의 주문 줄 사본이다. `shipping`이 갖고 넣은 뒤 바꾸지 않는다 (§5.7) |
| 배송 완료 | `deliver` | `SHIPPED` → `DELIVERED` |
| 행위자 | `actor` (`actorId`) | 명령을 보낸 회원. gateway가 넣은 `X-User-Id`의 `UserId`다. 관리자 명령에서는 그 관리자다 (§6) |
| 감사 컬럼 | `created_at` · `created_by` · `updated_at` · `updated_by` | 행을 만든 시각 · 행위자와 마지막으로 고친 시각 · 행위자. 사람이 직접 만들고 고치는 표에만 둔다 (§5 "감사 컬럼") |
| 인증 | `auth` | 가입 · 로그인으로 토큰을 받는 일. 애그리거트가 아니라 `user`의 진입점 이름이다 (`/api/auth`, `AuthCommandWebAdapter`). 어댑터는 `inbound/web/user/`에 둔다 |

**값 타입 (`libs/contracts/vo`)**: 여러 서비스가 같은 뜻으로 쓰는 값이다. 배송지의 셋은 `order`가 받아 `order.order.paid.v1`으로 `shipping`에 넘기므로 여기에 둔다. 한 서비스 안에서만 쓰는 값은 그 서비스의 `domain/<agg>/vo`에 둔다. 예: 분류 이름 `CategoryName`은 `catalog`만 쓰므로 `domain/category/vo`에 둔다. 분류 ID `CategoryId`는 `catalog.product.published.v1`으로 `display`에 넘어가므로 여기에 둔다 (§7). 정렬 `ProductSort`도 `catalog`의 조회에만 쓰는 enum이라 `catalog`의 `domain/product/enums`에 둔다. 상품 이름 `ProductName`과 상품 설명 `ProductDescription`은 `catalog`의 `domain/product/vo`에, 송장 번호 `TrackingNo`(`^[A-Z0-9-]{1,30}$`)는 `shipping`의 `domain/shipment/vo`에 둔다. 입고 수량은 따로 값 타입을 두지 않고 `Quantity`를 쓴다 (1 이상은 `inventory`의 `receive`가 지킨다, §5.3). 멱등 키 `IdempotencyKey`는 이벤트에 실리지 않지만 `order` · `payment` · `inventory`가 같은 규칙으로 받으므로 여기에 둔다. 이메일 `Email` · 비밀번호 `RawPassword` · 비밀번호 해시 `PasswordHash`는 `user`의 `domain/user/vo`에, 역할 `UserRole`은 `user`의 `domain/user/enums`에 둔다. 이벤트에는 감싼 문자열 그대로 실리고 받는 서비스는 다시 검증하지 않는다. [ADR-0015](../adr/0015-shared-api-contract-source.md)는 이 자리 규칙을 "공개 · 관리자 API의 요청 · 응답이나 이벤트에 실리는 값은 `libs/api/vo`, 서비스 안에서만 도는 값은 `domain/<agg>/vo`"로 바꾸기로 했다. 값 타입이 `libs/api`로 옮겨지기 전까지 코드의 자리는 이 문단과 아래 표대로다.

| 값 타입 | 감싸는 값 | 검증 |
|---|---|---|
| `UserId` | `String` (UUID) | UUID 형식 |
| `ProductId` | `String` | `^P[0-9]{4,9}$` |
| `CategoryId` | `String` | `^C[0-9]{4,9}$` |
| `OrderId` | `String` (UUID) | UUID 형식 |
| `PaymentId` | `String` (UUID) | UUID 형식 |
| `ShipmentId` | `String` (UUID) | UUID 형식 |
| `ImageUrl` | `String` | `http://` · `https://`로 시작하는 절대 URL 또는 `/`로 시작하는 경로. 1~2,048자, 공백 · 제어 문자 없음 |
| `RecipientName` | `String` | 앞뒤 공백을 지운 뒤 1~50자 |
| `RecipientPhone` | `String` | 숫자(`0`~`9`)와 하이픈(`-`)만, 9~13자. 하이픈도 글자 수에 든다 |
| `Address` | `String` | 앞뒤 공백을 지운 뒤 1~200자 |
| `Money` | `Long` (원) | `>= 0`, 덧셈 · 곱셈은 `Math.*Exact` |
| `Quantity` | `Long` (개) | `>= 0` |
| `IdempotencyKey` | `String` | `^[A-Za-z0-9_-]{1,64}$`. 값을 바꾸지 않는다 (대소문자를 가린다) |
| `OrderLineItem` | `ProductId` · `Quantity` | 수량 `> 0` |
| `ReservationRejectReason` · `PaymentDeclineReason` · `CancelReason` | enum | §7 |

## 4. 서비스 경계

| 서비스 | 소유하는 값 (이 서비스만 바꾼다) | 받아 두는 사본 | 하지 않는 일 |
|---|---|---|---|
| `user` | 회원, 비밀번호 해시, 역할, 토큰 발급 | - | 토큰 검증 (gateway가 한다) |
| `catalog` | 상품(이름 · 설명 · 가격 · 상태 · 분류 · 대표 이미지), 분류(이름 · 깊이 · 상위 분류 · 상태) | - | 재고 · 가격 계산 |
| `inventory` | 재고 수량, 재고 원장, 주문별 예약 | - | 주문 상태 판단, 가격 |
| `cart` | 장바구니 줄 | 상품 사본(표시 · 담기 검증) | 주문 만들기 |
| `order` | 주문 · 주문 줄 · 상태, 금액 계산, 결제 시한 · 만료 | 상품 사본(주문 검증 · 가격 고정) | 재고 수량, 결제 승인 |
| `payment` | 결제 시도와 승인 · 거절 결과 | 결제 대상(주문 사본) | 주문 상태 |
| `shipping` | 배송 · 송장 · 배송 상태 | 배송지 · 배송 줄(주문 사본) | 주문 상태 |
| `display` | 행사 · 기획전 ([F002](F002-display-main.md)) | 상품 사본(표시 · 분류), 판매 버킷 · 구매 이력(결제된 주문의 집계) | 상품 · 재고 · 주문 상태를 바꾸는 일, 이벤트 발행 |

서비스는 여덟이다. 앞의 일곱이 이 문서의 핵심 루프를 이루고, `display`는 그 이벤트를 받아 메인 화면을 만드는 끝단이다 (ADR-0012). `display`는 상품 사본을 처음 채울 때만 `catalog`의 내부 조회를 읽는다 (F002 §5.5). `display`의 데이터 · API · 불변식은 F002가 정본이다.

1. 서비스는 다른 서비스의 DB를 읽지 않는다. 필요한 값은 이벤트로 받아 사본을 두거나, 조회 API를 부른다.
2. 다른 서비스에 쓰기 HTTP를 보내지 않는다. M1의 서비스 간 동기 조회는 하나뿐이다: `order`가 주문을 받을 때 `cart`의 장바구니를 읽는다 (`GET lb://cart-service/internal/carts/{userId}`). M5에 하나가 더해진다: `display`가 상품 사본을 처음 채울 때 `catalog`의 공개 상품을 읽는다 (`GET lb://catalog-service/internal/products`, F002 §5.5).
3. 관리자 기능은 같은 서비스의 `/api/admin/**` 경로다. gateway가 `ADMIN` 역할만 통과시킨다 (ADR-0004).
4. 사본은 원본과 늦게 맞는다. 사본으로 판단한 결과(예: 공개된 상품인지)는 늦은 사본 때문에 거절될 수 있다. 이것은 지연이지 오류가 아니다.

## 5. 데이터

DB는 서비스마다 하나다 (`commerce_<svc>`). 모든 DB에 `processed_event(consumer, event_id)` · `outbox`가 있다 (`V1__init.sql`). 행은 지우지 않는다 (§9-8). 단, 장바구니 줄은 예외다. 회원이 지우고, 주문의 재고가 잡히면 `cart`가 지운다 (§8.2).

동시성은 행 잠금(`SELECT … FOR UPDATE` · `FOR SHARE`)과 조건부 UPDATE로 막는다. 낙관적 잠금용 `version` 컬럼은 두지 않는다.

**감사 컬럼**

사람(관리자 · 회원)의 요청이 직접 만들고 고치는 표에는 감사 컬럼 넷을 둔다: `created_at` · `created_by` · `updated_at` · `updated_by` ([ADR-0016](../adr/0016-audit-columns-on-human-edited-tables.md)).

| 표의 종류 | 표 | 감사 컬럼 |
|---|---|---|
| 관리자 · 회원이 직접 만들고 고치는 표 | `category` · `product` · `app_user` · `cart_line` | 넷을 모두 둔다 |
| 이벤트 소비로 생기고 바뀌는 표 | `stock_item` · `product_copy` · `payable_order` | 더하지 않는다. 표에 적힌 시각만 갖는다 |
| 넣기만 하는 표 | `stock_event` · `order_event` · `shipment_event` · `outbox` · `processed_event` · `order_line` · `order_shortage` · `reservation_line` · `shipment_line` | 두지 않는다 |
| 사가가 상태를 옮기는 표 | `orders` · `reservation` · `payment` · `shipment` | 두지 않는다. 바뀐 이유는 흔적 표가 맡는다 (§9-8) |

- `_at`은 UTC 시각이고 `_by`는 행위자의 `UserId`다 (§3). 넷 다 NOT NULL이다. `_by`에는 FK가 없다 (회원은 `commerce_user`에 있다, §4).
- 행을 만들 때 `updated_at = created_at`, `updated_by = created_by`로 넣는다. 두 짝이 같으면 고친 적이 없는 행이다.
- 행을 고치는 명령은 모두 `updated_at` · `updated_by`를 그 명령의 시각 · 행위자로 바꾼다. 상태 전이도 같다. 상태 시각(`published_at` · `deactivated_at`)과 그때의 `updated_at`은 같은 값이다.
- 값은 앱이 넣는다. 시각은 `Clock`, 행위자는 `X-User-Id`다 (§6). DB 기본값 · 트리거를 두지 않는다. DB는 CHECK로 `updated_at >= created_at`을 지킨다.
- 남는 것은 마지막 변경 한 번이다. 이전 값과 이전 변경자는 남지 않는다.
- 감사 값은 이벤트 페이로드와 API 응답에 싣지 않는다.
- 감사 컬럼이 생기기 전에 있던 행과 dev 시드 SQL의 행은 `created_by` · `updated_by`가 nil UUID(`00000000-0000-0000-0000-000000000000`)다. 행위자를 모른다는 뜻이고 앱은 이 값을 넣지 않는다.

### 5.1 `commerce_user`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `app_user` | `user_id`, `email`, `password_hash`, `role`, `created_at`, `created_by`, `updated_at`, `updated_by` | PK `user_id`. `email` UNIQUE(소문자로 정규화). `role IN ('USER','ADMIN')` |

- 칸: `user_id` `VARCHAR(36)`, `email` `VARCHAR(254)`, `password_hash` `VARCHAR(255)`, `role` `VARCHAR(16)`. 제약의 이름은 `pk_app_user` · `uq_app_user_email` · `chk_app_user_email_lower`(`email = lower(email)`) · `chk_app_user_password_hash`(비어 있지 않다) · `chk_app_user_role` · `chk_app_user_updated_order`(`updated_at >= created_at`)다.
- `user_id`는 UUID v4다. 가입 명령의 핸들러가 만들어 모델에 넘긴다. 도메인은 난수를 부르지 않는다 (§9-10).
- `email`에는 앱이 앞뒤 공백을 지우고 소문자로 바꾼 값(§3 `Email`)만 넣는다. DB는 소문자인지와 겹치지 않는지를 지킨다. 대소문자만 다른 이메일은 같은 회원이다.
- `password_hash`는 BCrypt(strength 10)의 결과다. 평문 비밀번호는 어디에도 적지 않는다. BCrypt는 입력의 앞 72바이트까지만 쓰므로 비밀번호의 상한은 글자 수가 아니라 바이트로 잰다. 넘는 값은 자르지 않고 가입 · 로그인 모두 400 `INVALID_REQUEST`로 거절한다.
- 관리자는 설정 `commerce.user.admin-emails`에 있는 이메일로 가입한 회원이다. 값은 env `USER_ADMIN_EMAILS`에서 오고 쉼표로 나눈다. 항목마다 `email`과 같은 정규화(앞뒤 공백 지우기 · 소문자)를 거쳐 비교한다. fallback은 없다. env가 없으면 부팅이 실패하고, 관리자 없이 띄우려면 빈 값을 준다. 역할은 가입 때 한 번 정하고 바꾸는 API는 없다. 설정을 바꿔도 이미 가입한 회원의 역할은 그대로다.
- 가입은 토큰 없이 오므로 행위자는 그 요청이 만든 회원 자신이다 (`created_by = updated_by = user_id`). M1에는 회원을 고치는 명령이 없어 `updated_*`는 `created_*`와 같다.
- 이메일 중복은 UNIQUE(`uq_app_user_email`)가 판정한다. 같은 이메일의 가입 둘이 동시에 와도 한쪽만 들어가고 다른 쪽은 409 `EMAIL_DUPLICATED`다 (§6).
- 로그인은 행을 바꾸지 않는다. 마지막 로그인 시각 · 실패 횟수를 남기지 않는다.
- `user`는 이벤트를 내지 않고 받지 않는다. 다른 서비스는 회원의 사본을 두지 않고 `X-User-Id`만 받는다 (§6).

### 5.2 `commerce_catalog`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `category` | `category_id`, `parent_id`, `parent_depth`, `depth`, `name`, `status`, `created_at`, `created_by`, `updated_at`, `updated_by`, `deactivated_at` | PK `category_id`. `depth` 1~3. 상위 분류와 깊이의 짝을 CHECK + 복합 FK로. `name` 1~30자. 같은 상위 분류 아래 `name` UNIQUE. 상태 `ACTIVE` → `INACTIVE`. `INACTIVE`이면 `deactivated_at` NOT NULL |
| `product` | `product_id`, `category_id`, `category_depth`, `name`, `description`, `price`, `image_url`, `status`, `created_at`, `created_by`, `updated_at`, `updated_by`, `published_at` | PK `product_id`. `name` 1~100자, `description` 0~1,000자. `price > 0`. `image_url`은 NULL이거나 1~2,048자. 상태 `DRAFT` → `PUBLISHED`. `PUBLISHED`이면 `published_at` NOT NULL. (`category_id`, `category_depth`) FK → `category`, `category_depth = 3` |

- `product_id`는 `catalog`가 시퀀스로 매긴다 (`P0001` …). `category_id`도 시퀀스로 매긴다 (`C0001` …).
- `category`는 지우지 않는다. 깊이와 상위 분류는 만든 뒤 바뀌지 않는다 (분류 이동은 없다). 바뀌는 것은 `name`과 `status`뿐이다.
- 분류 이름 변경 · 비활성화와 상품 공개는 그 행의 `updated_at` · `updated_by`를 바꾼다 (§5 "감사 컬럼"). 이미 비활성인 분류의 비활성화, 이미 공개된 상품의 공개처럼 아무것도 바꾸지 않는 명령은 감사 컬럼도 바꾸지 않는다.
- 이름과 설명의 길이는 값 타입(`CategoryName` · `ProductName` · `ProductDescription`, §3)이 글자 수로 검증하고 어긋나면 400 `INVALID_REQUEST`다 (§6). DB도 CHECK(`char_length`)로 같은 상한을 지킨다. 설명도 앞뒤 공백을 지운 값으로 저장한다.
- 상품 이름은 앞뒤 공백을 지운 값으로 저장한다. 앱이 지운 값을 넣고, DB도 CHECK `name = btrim(name, …)`로 앞뒤에 ASCII 공백류가 없는 이름만 받는다. 이름은 `catalog.product.published.v1`으로 `cart` · `order`의 사본에 그대로 퍼진다 (`inventory`는 이름을 갖지 않는다).
- 대표 이미지(`image_url`)는 `ImageUrl`로 검증한 값이거나 NULL이다. `catalog`는 그 주소의 이미지를 읽거나 확인하지 않는다. 올린 그림의 주소(`/images/uploads/…`)도 밖의 주소와 똑같이 다룬다 ("상품 이미지 올리기"). 이름처럼 `catalog.product.published.v1`으로 `cart` · `order`의 사본에 퍼진다.

**분류의 깊이를 DB가 지키는 방법**

CHECK는 다른 행을 볼 수 없어서 "상위 분류의 깊이 = 자기 깊이 - 1"을 CHECK만으로 막지 못한다. 상위 분류의 깊이를 자기 행에 `parent_depth`로 적고 복합 FK로 원본과 맞춘다.

- `category`에 UNIQUE (`category_id`, `depth`)를 둔다. 복합 FK가 가리킬 대상이다.
- CHECK: `depth = 1`이면 `parent_id` · `parent_depth`가 둘 다 NULL이고, `depth`가 2 · 3이면 둘 다 NOT NULL이고 `parent_depth = depth - 1`이다.
- FK (`parent_id`, `parent_depth`) → `category` (`category_id`, `depth`). 대분류는 두 칸이 NULL이라 FK 검사를 받지 않는다 (`MATCH SIMPLE`).
- 같은 방법으로 상품은 소분류에만 붙는다: `product.category_depth`는 CHECK로 3이고, FK (`category_id`, `category_depth`) → `category` (`category_id`, `depth`).
- 깊이는 바뀌지 않으므로 이 사본이 원본과 어긋날 일이 없다. 앱도 같은 규칙을 먼저 검증해 오류 코드(§6)를 정한다. DB 제약은 앱이 놓친 것을 막는 마지막 줄이다.

**분류 이름의 유일성**

- 같은 상위 분류 아래에서 이름이 겹치지 않는다. 비활성 분류도 이름을 차지한다.
- 대분류는 `parent_id`가 NULL이라 보통 UNIQUE로는 겹침을 막지 못한다. 부분 UNIQUE 인덱스 두 개로 나눈다: (`parent_id`, `name`) `WHERE parent_id IS NOT NULL`, (`name`) `WHERE parent_id IS NULL`. `NULLS NOT DISTINCT`(PostgreSQL 15+)는 쓰지 않는다. 테스트용 embedded-postgres의 버전에서도 같은 스키마가 돌아야 한다.
- 이름은 앞뒤 공백을 지운 값으로 저장하고 비교한다 (`CategoryName`). DB도 CHECK `name = btrim(name, …)`로 앞뒤에 ASCII 공백류가 없는 이름만 받는다. 앱만 지우면 공백만 다른 형제 이름을 부분 UNIQUE 인덱스가 막지 못하기 때문이다.

**상태를 보는 규칙과 동시성**

활성 여부는 시간이 지나며 바뀌므로 FK로 막을 수 없다. 앱이 한 트랜잭션 안에서 행을 잠그고 판단한다.

| 일 | 잠그는 것 | 판단 |
|---|---|---|
| 분류 생성 (`depth` 2 · 3) | 상위 분류 `FOR SHARE` | 상위 분류가 있고 `ACTIVE`이고 깊이가 1 · 2다 |
| 상품 등록 · 공개 | 상품의 분류 `FOR SHARE` | 분류가 있고 `ACTIVE`이고 소분류다 |
| 분류 비활성화 | 그 분류 `FOR UPDATE` | 잠근 뒤의 새 문장으로 `ACTIVE`인 아래 분류가 없는지 본다 |
| 분류 이름 변경 | 그 분류 `FOR UPDATE` | `ACTIVE`이다. 이름 겹침은 UNIQUE 인덱스가 판정한다 |

- `FOR SHARE`와 `FOR UPDATE`가 부딪혀, 비활성화와 그 아래의 생성 · 상품 등록은 한쪽이 커밋된 뒤에 다른 쪽이 판단한다. 비활성화가 먼저면 생성 · 등록이 거절되고, 생성이 먼저면 비활성화가 거절된다.
- FK 검사가 거는 `FOR KEY SHARE`는 상태 UPDATE와 부딪히지 않으므로 이 잠금을 대신하지 못한다.

**분류로 상품 찾기**

- 깊이가 3으로 고정이라 재귀 쿼리 없이 소분류 → 중분류 → 대분류 조인으로 푼다. 분류 X로 찾으면 소분류 c3에 대해 `c3 = X` 또는 `c3.parent = X` 또는 `c3.parent.parent = X`인 상품이 나온다.
- 공개 조회에서는 c3부터 X까지 지나는 분류가 모두 `ACTIVE`인 경우만 센다. 비활성화가 아래에서 위로만 되므로 실제로는 c3가 `ACTIVE`인지만 보면 된다.
- 인덱스: `category (parent_id)`, `product (category_id) WHERE status = 'PUBLISHED'`.

**상품 찾기 (검색 · 정렬 · 페이지)**

공개 상품 목록(`GET /api/products`)은 분류 · 검색어 · 정렬을 함께 받는다. 조건은 모두 AND다.

| 쿼리 | 값 | 없으면 | 규칙 |
|---|---|---|---|
| `categoryId` | 분류 ID | 전체 | 위 "분류로 상품 찾기" |
| `q` | 검색어 | 좁히지 않는다 | 앞뒤 공백을 지운 뒤 1~50자. 지운 뒤 비면 없는 것과 같다. 상품명에 그 글자가 이어서 들어 있으면 맞는다 (대소문자를 가리지 않는다). 띄어쓰기로 나누지 않고 설명은 보지 않는다 |
| `sort` | `LATEST` · `PRICE_ASC` · `PRICE_DESC` | `LATEST` | 아래 표 |
| `size` | 1~50 | 20 | 한 페이지의 행 수 |
| `cursor` | 앞 응답의 `nextCursor` | 첫 페이지 | 같은 `categoryId` · `q` · `sort`와 함께 보낸다 |

| `sort` | 순서 | 동률일 때 |
|---|---|---|
| `LATEST` | `published_at` 내림차순 | `product_id` 내림차순 |
| `PRICE_ASC` | `price` 오름차순 | `product_id` 오름차순 |
| `PRICE_DESC` | `price` 내림차순 | `product_id` 오름차순 |

- 검색은 `name ILIKE '%' || q || '%'`다. `q` 안의 `%` · `_` · `\`는 글자 그대로 찾도록 이스케이프한다. 검색용 인덱스는 두지 않는다 (전문 검색은 하지 않는다, §11).
- 페이지는 keyset이다. `OFFSET`을 쓰지 않는다. 커서는 마지막 행의 (정렬 값, `product_id`)를 담은 불투명 문자열이고, 다음 페이지는 그 짝보다 뒤인 행부터다. `size + 1`행을 읽어 한 행이 남으면 `nextCursor`를 주고, 남지 않으면 `nextCursor`가 없다 (마지막 페이지).
- 정렬 값과 `product_id`의 짝은 상품마다 다르고 M1에서 바뀌지 않으므로(가격 변경 · 재공개가 없다) 페이지 사이에 행이 겹치거나 빠지지 않는다. 그 사이 새로 공개된 상품은 `LATEST`의 첫 페이지 쪽에 들어가 뒤 페이지에는 나오지 않는다.
- 값이 틀린 `sort` · `size` · `q`(51자 이상) · 풀 수 없는 `cursor`는 400 `INVALID_REQUEST`다 (§6).
- 인덱스: `product (published_at DESC, product_id DESC) WHERE status = 'PUBLISHED'`, `product (price, product_id) WHERE status = 'PUBLISHED'`.

**관리자의 상품 목록**

관리자의 상품 목록(`GET /api/admin/products`)은 `DRAFT`를 포함한 모든 상품을 준다. 등록만 한 상품을 다시 찾아 공개하는 데 쓴다.

| 쿼리 | 값 | 없으면 | 규칙 |
|---|---|---|---|
| `status` | `DRAFT` · `PUBLISHED` | 전체 | 그 상태의 상품만 |
| `size` | 1~50 | 20 | 한 페이지의 행 수 |
| `cursor` | 앞 응답의 `nextCursor` | 첫 페이지 | 같은 `status`와 함께 보낸다 |

- 순서는 `created_at` 내림차순이고 동률이면 `product_id` 내림차순이다. `DRAFT`에는 `published_at`이 없어 공개 목록의 `LATEST`를 쓰지 못한다.
- 분류 · 검색어 · 정렬은 받지 않는다. 공개 목록의 쿼리(`categoryId` · `q` · `sort`)가 와도 오류가 아니고 무시한다. 값을 보지 않으므로 틀린 값이어도 같다.
- `size`의 규칙은 공개 목록과 같다 (1~50, 없으면 20).
- 페이지는 "상품 찾기"와 같은 keyset이다. 커서는 마지막 행의 (`created_at`, `product_id`)를 담은 불투명 문자열이다. `size + 1`행을 읽어 한 행이 남으면 `nextCursor`를 주고, 남지 않으면 `nextCursor`가 없다.
- 커서는 `status`를 담지 않는다. 순서가 `status`와 무관해 커서가 가리키는 자리는 `status`가 달라도 같기 때문이다 (공개 목록의 `sort`는 순서를 바꾸므로 커서에 담긴다). 다른 `status`로 받은 커서를 보내도 400이 아니고, 그 자리 뒤의 행을 지금 요청의 `status`로 걸러 준다. 한 목록을 끝까지 읽으려면 같은 `status`와 함께 보낸다.
- 공개 목록의 커서는 관리자 목록에서 풀 수 없는 `cursor`다.
- 페이지 사이에 상품이 공개되면 `status`로 좁힌 목록에서 그 행이 빠질 수 있다. 행이 겹치지는 않는다. 그 사이 새로 등록된 상품은 첫 페이지 쪽에 들어가 뒤 페이지에는 나오지 않는다.
- 값이 틀린 `status`(`DRAFT` · `PUBLISHED`가 아닌 값. 소문자 · 빈 값 포함) · `size` · 풀 수 없는 `cursor`는 400 `INVALID_REQUEST`다 (§6).
- 응답의 모양은 §6 "`catalog` 관리자 조회의 응답"이다.
- 인덱스: `product (created_at DESC, product_id DESC)`.

**상품 이미지 올리기**

관리자가 상품의 대표 이미지 파일을 올리고(`POST /api/admin/products/images`) 받은 `imageUrl`을 상품 등록에 넣는다. 올리기와 등록은 따로다. 올리기는 `catalog`의 표와 이벤트를 건드리지 않고 오브젝트 저장소에 객체 하나를 넣는다 ([ADR-0013](../adr/0013-product-image-upload-object-storage.md)).

| 규칙 | 값 | 어긋나면 |
|---|---|---|
| 요청 | `multipart/form-data`, 파일 파트 `file` 하나 | 파트가 없거나 0바이트면 400 `INVALID_REQUEST` |
| 형식 | JPEG · PNG · WebP | 422 `IMAGE_TYPE_NOT_SUPPORTED` |
| 크기 | 1~2,097,152바이트 (2MiB) | 422 `IMAGE_TOO_LARGE` |

- 형식은 파일 앞머리의 서명으로 판정한다: JPEG `FF D8 FF`, PNG `89 50 4E 47 0D 0A 1A 0A`, WebP는 0~3번째 바이트 `RIFF`와 8~11번째 바이트 `WEBP`. 파트의 `Content-Type`과 파일 이름은 보지 않는다. 판정은 순수 함수다 (§9-10).
- 저장소의 버킷은 `commerce-images`, 객체의 키는 `uploads/<UUID>.<확장자>`다. 확장자는 판정한 형식의 `jpg` · `png` · `webp`이고 객체의 `Content-Type`도 판정한 형식의 것이다 (`image/jpeg` · `image/png` · `image/webp`). 올린 사람이 준 이름은 쓰지 않는다.
- 응답은 201이고 `imageUrl`(`/images/` + 키, §3의 `ImageUrl`) · `contentType` · `size`(바이트)다.
- 파일은 받은 그대로 넣는다. 크기 변환 · 다시 인코딩 · 메타데이터 제거를 하지 않는다 (§11).
- 멱등 키를 받지 않는다. 같은 파일을 두 번 올리면 객체가 둘이고 주소가 다르다. 객체는 넣은 뒤 바뀌지 않는다.
- 올린 그림의 기록을 DB에 두지 않는다. 상품에 붙이지 않은 그림은 저장소에 남고 지우지 않는다. 상품 등록은 `imageUrl`이 올린 그림인지 확인하지 않는다.
- 저장소에 쓰지 못하면 503 `IMAGE_STORAGE_UNAVAILABLE`이다. 상품 등록 · 공개 · 조회는 저장소를 부르지 않는다.
- 공개 주소 `/images/**`의 읽기는 `catalog`를 거치지 않는다. 리버스 프록시가 저장소로 바로 넘긴다 (ADR-0013). 시드 상품의 그림(`/images/products/<slug>.webp`)과 메인 배너(`/images/banners/<이름>.webp`)도 같은 버킷에 있다.

### 5.3 `commerce_inventory`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `stock_item` | `product_id`, `available_quantity`, `reserved_quantity` | PK `product_id`. 두 수량 `>= 0` (CHECK) |
| `reservation` | `order_id`, `user_id`, `status`, `reserved_at`, `closed_at` | PK `order_id`. 상태 `RESERVED` → `COMMITTED` · `RELEASED`. 끝 상태이면 `closed_at` NOT NULL |
| `reservation_line` | `order_id`, `product_id`, `quantity` | PK (`order_id`, `product_id`). `quantity > 0` |
| `stock_event` | `product_id`, `seq`, `event_type`, `available_delta`, `reserved_delta`, `ref_id`, `occurred_at` | append-only 원장. PK (`product_id`, `seq`). (`event_type`, `ref_id`, `product_id`) UNIQUE |

**재고 원장 (`stock_event`)**

| `event_type` | 언제 | `available_delta` | `reserved_delta` | `ref_id` |
|---|---|---|---|---|
| `RECEIVE` | 관리자 입고 | `+q` | 0 | 입고 요청의 `Idempotency-Key` |
| `RESERVE` | 주문 예약 | `-q` | `+q` | `orderId` |
| `RELEASE` | 취소 · 만료로 해제 | `+q` | `-q` | `orderId` |
| `COMMIT` | 결제로 확정 | 0 | `-q` | `orderId` |

- 상품마다 `available_delta` 합은 `available_quantity`, `reserved_delta` 합은 `reserved_quantity`와 같다.
- 총량(`available + reserved`)을 바꾸는 줄은 `RECEIVE`(+)와 `COMMIT`(-)뿐이다 (§9-1).
- **예약은 한 트랜잭션이다.** 주문의 줄을 `product_id` 오름차순으로 `SELECT … FOR UPDATE`로 잠그고, 순수 함수(`reserve`)가 줄마다 가용 재고가 충분한지 판단한다. 모두 충분하면 줄마다 조건부 UPDATE(`available_quantity >= q`)를 하고, 하나라도 모자라면 아무 수량도 바꾸지 않고 거절한다. 잠금 순서가 같아 두 주문이 서로를 기다리지 않는다.
- `seq`는 그 `stock_item` 행을 잠근 뒤 `max(seq) + 1`로 매긴다.
- **입고는 한 트랜잭션이다.** `stock_item` 행을 `SELECT … FOR UPDATE`로 잠근다. 행이 없으면 404 `PRODUCT_NOT_FOUND`다. 같은 (`RECEIVE`, 멱등 키, 상품)의 원장 줄이 있으면 수량을 바꾸지 않고 §6의 멱등 규칙대로 답한다. 없으면 순수 함수(`receive`)가 낸 가용 수량으로 행을 고치고 원장 줄(`RECEIVE`, `+q`, `ref_id` = 멱등 키, `occurred_at` = `Clock`의 시각)을 넣는다. 수량은 `Quantity`(§3)이고, `receive`가 1 이상인지 본다 (0이면 `IllegalArgumentException`). 상한은 없다. 입고는 이벤트를 내지 않는다 (재고 수량을 사본으로 갖는 서비스가 없다).

**재고 여러 건 조회**

관리자의 재고 조회는 둘이다. 상품 하나(`GET /api/admin/inventory/{productId}`)와 여러 개(`GET /api/admin/inventory?productIds=`)다. 여러 건 조회는 관리자 화면이 상품 목록 한 페이지의 재고를 한 번에 붙이는 데 쓴다.

| 쿼리 | 값 | 없으면 | 규칙 |
|---|---|---|---|
| `productIds` | 쉼표로 이은 상품 ID 1~50개 (`P0001,P0002`) | 400 | 같은 ID가 여러 번 오면 한 번으로 센다 |

- 응답은 `items[]`이고 `product_id` 오름차순이다. 페이지로 끊지 않는다. 항목의 칸은 §6 "`inventory`의 요청과 응답"이다.
- 재고 행이 없는 상품(공개되지 않았거나 `product.published`가 아직 오지 않았다)은 `items[]`에 싣지 않는다. 상품 하나를 묻는 조회는 그때 404 `PRODUCT_NOT_FOUND`이지만, 여러 건 조회는 하나가 없다고 전체를 거절하지 않는다. 방금 공개한 상품이 섞인 목록도 나머지의 재고를 보여 주어야 하기 때문이다. 부른 쪽은 돌아오지 않은 ID를 "재고 행이 아직 없다"로 읽는다.
- `productIds`가 없거나 비었거나, 51개 이상이거나, `ProductId`로 만들 수 없는 값이 섞이면 400 `INVALID_REQUEST`다 (§6).
- 한 문장(`WHERE product_id IN (…)`)으로 읽는다. 상품 사이의 수량은 같은 시점의 값이다.

### 5.4 `commerce_cart`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `cart_line` | `user_id`, `product_id`, `quantity`, `added_at`, `created_by`, `updated_at`, `updated_by` | PK (`user_id`, `product_id`). `quantity` 1~99. 회원당 20줄 이하 |
| `product_copy` | `product_id`, `name`, `price`, `image_url`, `published_at` | `catalog.product.published.v1` 사본. `image_url`은 NULL일 수 있다 |

- `updated_at`은 줄을 만들거나 수량을 정할 때마다(`PUT`) `cart`의 `Clock`으로 적는다. 같은 수량으로 다시 담아도 바뀐다. 주문 뒤 장바구니를 비울 때 이 값을 접수 시각과 비교한다 (§8.2).
- 감사 컬럼의 만든 시각은 `added_at`이다 (`created_at`을 따로 두지 않는다). `created_by` · `updated_by`는 그 장바구니의 회원이다. 줄을 지우면 행이 없어지므로 지운 기록은 남지 않는다.
- 사본이 없는 상품(공개되지 않았거나 사본이 아직 오지 않았다)을 담으면 404다 (§6).
- 20줄 상한은 담기 트랜잭션이 지킨다. 새 줄을 넣기 전에 그 회원의 줄을 `FOR UPDATE`로 잠그고, 잠근 뒤의 새 문장으로 줄 수를 센다. 같은 회원의 담기 둘이 같은 줄들을 잠그므로 한쪽이 커밋된 뒤에 다른 쪽이 센다. 20줄이면 422 `CART_LINE_LIMIT`.

### 5.5 `commerce_order`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `orders` | `order_id`, `user_id`, `status`, `items_amount`, `shipping_fee`, `total_amount`, `recipient_name`, `recipient_phone`, `address`, `idempotency_key`, `payment_deadline`, `reject_reason`, `cancel_reason`, `placed_at` | PK `order_id`. (`user_id`, `idempotency_key`) UNIQUE. `total_amount = items_amount + shipping_fee`. 상태와 사유 · 시한의 짝을 CHECK로 |
| `order_line` | `order_id`, `line_no`, `product_id`, `product_name`, `image_url`, `unit_price`, `quantity`, `line_amount` | PK (`order_id`, `line_no`). `line_amount = unit_price × quantity`. (`order_id`, `product_id`) UNIQUE. `product_name` · `image_url`은 접수 때 사본의 값이고 그 뒤 바뀌지 않는다. `image_url`은 NULL일 수 있다 |
| `order_shortage` | `order_id`, `product_id`, `requested`, `available` | PK (`order_id`, `product_id`). `requested > 0`, `available >= 0`. `inventory.reservation.rejected.v1`의 `shortages[]` 사본이고 넣은 뒤 바뀌지 않는다 |
| `order_event` | `order_id`, `seq`, `event_type`, `detail`, `occurred_at` | append-only. PK (`order_id`, `seq`) |
| `product_copy` | `product_id`, `name`, `price`, `image_url`, `published_at` | `catalog.product.published.v1` 사본. `image_url`은 NULL일 수 있다 |

**주문 상태**

```mermaid
stateDiagram-v2
  [*] --> PENDING: 주문 접수
  PENDING --> AWAITING_PAYMENT: reservation.reserved
  PENDING --> REJECTED: reservation.rejected
  AWAITING_PAYMENT --> PAID: payment.approved
  AWAITING_PAYMENT --> CANCELLED: 회원 취소 · 결제 시한 만료
  PAID --> SHIPPED: shipment.shipped
  SHIPPED --> DELIVERED: shipment.delivered
```

| 상태 | 뜻 | 사유 · 시한 |
|---|---|---|
| `PENDING` | 접수했고 재고 예약을 기다린다 | - |
| `REJECTED` | 재고 예약이 거절됐다 (끝) | `reject_reason` NOT NULL |
| `AWAITING_PAYMENT` | 재고가 잡혔고 결제를 기다린다 | `payment_deadline` NOT NULL |
| `CANCELLED` | 결제 전에 취소 · 만료됐다 (끝) | `cancel_reason` NOT NULL (`USER_REQUESTED` · `PAYMENT_EXPIRED`) |
| `PAID` | 결제됐다 | - |
| `SHIPPED` | 출고됐다 | - |
| `DELIVERED` | 배송 완료 (끝) | - |

- 상태는 위 화살표로만 바뀐다. 전이마다 `order_event` 한 줄을 같은 트랜잭션에 쓴다. 전이가 아닌 기록 둘(`PAYMENT_DECLINED` · `PAYMENT_AFTER_CANCEL`, §8.2 · §8.3)도 `order_event`에 쓴다.
- `order_event.seq`는 그 `orders` 행을 `FOR UPDATE`로 잠근 뒤 `max(seq) + 1`로 매긴다. 전이가 아닌 기록도 행을 잠근다. `shipment_event.seq`도 `shipment` 행을 잠그고 같은 방법으로 매긴다.
- 상태 변경은 조건부 UPDATE(`WHERE order_id = ? AND status = ?`)로 한다. 0행일 때의 처리는 §7 "토픽 사이의 순서"다.
- `PENDING`에는 타임아웃이 없다. `order.placed` · `reservation.*`이 DLT로 가면 그 주문은 DLT를 다시 넣을 때까지 `PENDING`에 남는다 (§7 DLT, §12).

**모자란 상품 (`order_shortage`)**

- `order`는 `reservation.rejected`를 받으면 `PENDING → REJECTED` 전이와 같은 트랜잭션에 `shortages[]`의 줄을 `order_shortage`에 넣는다. 어느 줄이 담기는지는 §8.2의 표다.
- `available`은 `inventory`가 거절한 때의 가용 재고다. 지금의 재고가 아니다. `order`는 이 값을 고치거나 다시 묻지 않는다 (재고의 소유자는 `inventory`다, §9-3).
- `reason`이 `UNKNOWN_PRODUCT`이면 `available`은 0이고 "재고 0"이 아니라 "아직 모르는 상품"이라는 뜻이다. 구별은 `orders.reject_reason`으로 한다.
- 주문 상세(`GET /api/orders/{orderId}`)가 `shortages[]`(`productId` · `requested` · `available`)로 준다. `REJECTED`가 아닌 주문은 빈 배열이다. 주문 목록에는 싣지 않는다.
- 재처리로 같은 `rejected`가 다시 와도 전이의 조건부 UPDATE가 0행이라 다시 넣지 않는다 (§7).

**주문 찾기 (상태 · 페이지)**

주문 목록(`GET /api/orders`)은 그 회원의 주문만 준다.

| 쿼리 | 값 | 없으면 | 규칙 |
|---|---|---|---|
| `status` | 주문 상태 일곱 가운데 하나 | 전체 | 그 상태의 주문만 |
| `size` | 1~50 | 20 | 한 페이지의 행 수 |
| `cursor` | 앞 응답의 `nextCursor` | 첫 페이지 | 같은 `status`와 함께 보낸다 |

- 순서는 접수 시각(`placed_at`) 내림차순이고 동률이면 `order_id` 내림차순이다.
- 페이지는 상품 목록과 같은 keyset이다 (§5.2 "상품 찾기"). 커서는 마지막 행의 (`placed_at`, `order_id`)를 담은 불투명 문자열이고, `size + 1`행을 읽어 한 행이 남으면 `nextCursor`를 준다.
- `placed_at`과 `order_id`는 바뀌지 않으므로 페이지 사이에 행이 겹치지 않는다. 그 사이 접수한 주문은 첫 페이지 쪽에 들어가 뒤 페이지에는 나오지 않는다. `status`로 좁힌 목록에서는 페이지 사이에 상태가 바뀐 주문이 빠질 수 있다.
- 값이 틀린 `status` · `size` · 풀 수 없는 `cursor`는 400 `INVALID_REQUEST`다 (§6).
- 인덱스: `orders (user_id, placed_at DESC, order_id DESC)`.

### 5.6 `commerce_payment`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `payable_order` | `order_id`, `user_id`, `amount`, `payment_deadline`, `status`, `updated_at` | PK `order_id`. 상태 `OPEN` → `PAID` · `CLOSED` |
| `payment` | `payment_id`, `order_id`, `user_id`, `amount`, `status`, `decline_reason`, `card_last4`, `idempotency_key`, `requested_at` | PK `payment_id`. (`user_id`, `idempotency_key`) UNIQUE. `status IN ('APPROVED','DECLINED')`. `order_id`마다 `APPROVED`는 하나 (부분 UNIQUE 인덱스) |

- 결제 요청은 한 트랜잭션이다. `payable_order`가 `OPEN`이고 시한 전이고 그 회원의 것일 때만 모의 PG를 부른다. 요청은 금액을 받지 않고 `payable_order.amount`로 결제한다. 승인이면 `payable_order`를 `PAID`로 조건부 UPDATE하고 `payment`(`APPROVED`)와 outbox를 쓴다.
- 모의 PG는 순수 함수다(§9-10). 외부 호출이 아니므로 트랜잭션 안에서 부른다.
- `order.cancelled`를 받으면 `OPEN → CLOSED`로 조건부 UPDATE한다. 이미 `PAID`면 바꾸지 않는다 (승인된 결제 기록은 M2 환불의 근거다, §8.3). 행이 아직 없으면 `order.confirmed`가 먼저 처리될 때까지 재시도한다 (§7).

### 5.7 `commerce_shipping`

| 표 | 주요 컬럼 | 불변식 |
|---|---|---|
| `shipment` | `shipment_id`, `order_id`, `user_id`, `recipient_name`, `recipient_phone`, `address`, `status`, `tracking_no`, `created_at`, `shipped_at`, `delivered_at` | PK `shipment_id`. `order_id` UNIQUE. 상태 `READY` → `SHIPPED` → `DELIVERED`. 상태와 시각 · 송장의 짝을 CHECK로 |
| `shipment_line` | `shipment_id`, `line_no`, `product_id`, `product_name`, `image_url`, `quantity` | PK (`shipment_id`, `line_no`). (`shipment_id`, `product_id`) UNIQUE. `quantity > 0`. `order.order.paid.v1`의 `lines[]` 사본이고 넣은 뒤 바뀌지 않는다. `image_url`은 NULL일 수 있다 |
| `shipment_event` | `shipment_id`, `seq`, `event_type`, `occurred_at` | append-only. PK (`shipment_id`, `seq`) |

- `tracking_no`는 `TrackingNo`로 검증한 값이다 (§3). 어긋나면 출고가 400 `INVALID_REQUEST`다 (§6). DB도 CHECK로 같은 형식을 지킨다.
- `shipping`은 `order.paid`를 받아 `shipment`(`READY`)를 만드는 트랜잭션에 `lines[]`를 `shipment_line`에 넣는다 (§8.2). `line_no`는 `lines[]`의 순서(1부터)이고 주문 줄의 순서와 같다. 상품 이름 · 대표 이미지는 주문 줄에 고정된 값이라(§9-7) 그 뒤 상품이 바뀌어도 그대로다. `shipping`은 `catalog` · `order`에 다시 묻지 않는다.

**관리자의 배송 목록**

관리자의 배송 목록(`GET /api/admin/shipments`)은 모든 회원의 배송을 준다. 출고 · 배송 완료에 필요한 `shipmentId`를 여기서 얻는다. 회원의 배송 조회(`GET /api/shipments?orderId=`)는 자기 주문의 것만 준다.

| 쿼리 | 값 | 없으면 | 규칙 |
|---|---|---|---|
| `status` | `READY` · `SHIPPED` · `DELIVERED` | 전체 | 그 상태의 배송만 |
| `size` | 1~50 | 20 | 한 페이지의 행 수 |
| `cursor` | 앞 응답의 `nextCursor` | 첫 페이지 | 같은 `status`와 함께 보낸다 |

- 순서는 `status`에 따라 다르다. `status=READY`이면 `created_at` 오름차순이고 동률이면 `shipment_id` 오름차순이다. 출고를 기다린 지 오래된 배송이 먼저 나온다. 그 밖(`SHIPPED` · `DELIVERED` · 전체)은 `created_at` 내림차순이고 동률이면 `shipment_id` 내림차순이다.
- 페이지는 상품 목록과 같은 keyset이고(§5.2 "상품 찾기"), 커서는 마지막 행의 (`created_at`, `shipment_id`)를 담은 불투명 문자열이다. 다음 페이지는 그 순서에서 그 짝보다 뒤인 행부터다.
- 행은 `shipmentId` · `orderId` · 상태 · 배송지 · 송장 번호 · 시각 셋 · 배송 줄 `lines[]`(`productId` · `productName` · `imageUrl` · `quantity`, `line_no` 순)이다. 한 배송의 줄은 20개 이하라(§2) 줄을 따로 끊지 않는다.
- 페이지 사이에 출고 · 배송 완료된 배송은 `status`로 좁힌 목록에서 빠질 수 있다. 행이 겹치지는 않는다.
- 값이 틀린 `status` · `size` · 풀 수 없는 `cursor`는 400 `INVALID_REQUEST`다 (§6).
- 인덱스: `shipment (created_at DESC, shipment_id DESC)`. 오름차순은 같은 인덱스를 거꾸로 읽는다.

## 6. 진입점 API (gateway 뒤)

인증이 필요한 요청은 gateway가 JWT를 검증하고 `X-User-Id`를 넣는다. `/api/admin/**`은 gateway가 토큰의 `scope`에 `ADMIN`이 있을 때만 통과시킨다 (ADR-0004). 버전은 헤더 `X-API-Version`(없으면 1, ADR-0006). 쓰기 요청 중 재시도가 돈 · 재고를 바꾸는 것은 `Idempotency-Key` 헤더가 필수다. 값은 §3의 `IdempotencyKey`다. 헤더가 없으면 프레임워크의 400이고 `IdempotencyKey`로 만들 수 없는 값이면 400 `INVALID_REQUEST`다.

감사 컬럼이 있는 표(§5 "감사 컬럼")를 만들거나 고치는 명령은 `X-User-Id`를 행위자로 쓴다. WebAdapter가 헤더를 `UserId`로 만들어 커맨드에 싣고(`actorId`), 핸들러가 `Clock`의 시각과 함께 행에 적는다. `catalog`의 관리자 명령(분류 생성 · 이름 변경 · 비활성화, 상품 등록 · 공개)과 `cart`의 담기가 여기에 든다. 헤더가 없으면 프레임워크의 400이고 `UserId`로 만들 수 없는 값이면 400 `INVALID_REQUEST`다. 가입은 토큰이 없어 새 회원 자신이 행위자다 (§5.1). 상품 이미지 올리기는 표를 건드리지 않아 행위자를 쓰지 않는다.

엔드포인트는 노출 대상에 따라 세 표로 나눈다: 공개 · 관리자 · 서비스 내부. WebAdapter 칸은 그 엔드포인트를 받는 어댑터다. 이름은 `<Agg>[Admin|Internal]{Command|Query}WebAdapter`이고 한 어댑터는 경로 접두어 하나를 가지므로, 같은 애그리거트라도 접두어가 다르면 어댑터가 갈린다.

**공개 API**: gateway를 지난다. 인증은 없음 또는 회원이다.

| 메서드 · 경로 | 서비스 | 인증 | WebAdapter | 응답 |
|---|---|---|---|---|
| `POST /api/auth/signup` | user | 없음 | `AuthCommandWebAdapter` | 201 `userId`. 본문은 `email` · `password` (아래 "`user`의 요청과 응답") |
| `POST /api/auth/login` | user | 없음 | `AuthCommandWebAdapter` | 200 `accessToken` · `expiresAt`. 본문은 `email` · `password` |
| `GET /api/users/me` | user | 회원 | `UserQueryWebAdapter` | 200 `userId` · `email` · `role` |
| `GET /api/products?categoryId=&q=&sort=&size=&cursor=` | catalog | 없음 | `ProductQueryWebAdapter` | 200 `items[]` · `nextCursor` (`PUBLISHED`만). `categoryId`를 주면 그 아래 활성 소분류의 상품까지. 검색 · 정렬 · 페이지는 §5.2 "상품 찾기". 행에 `categoryId` · `imageUrl` |
| `GET /api/products/{productId}` | catalog | 없음 | `ProductQueryWebAdapter` | 200 (`PUBLISHED`만). 응답에 `categoryId` · `imageUrl` |
| `GET /api/categories` | catalog | 없음 | `CategoryQueryWebAdapter` | 200 활성 분류의 나무 |
| `GET /api/carts/me` | cart | 회원 | `CartQueryWebAdapter` | 200 줄(사본의 이름 · 가격 · `imageUrl`) · 사본 가격 합 |
| `PUT /api/carts/me/lines/{productId}` | cart | 회원 | `CartCommandWebAdapter` | 200 (수량을 정한다) |
| `DELETE /api/carts/me/lines/{productId}` | cart | 회원 | `CartCommandWebAdapter` | 204 |
| `POST /api/orders` (`Idempotency-Key`) | order | 회원 | `OrderCommandWebAdapter` | 202 `orderId` · `PENDING`. 본문은 배송지(`recipientName` · `recipientPhone` · `address`, §3의 값 타입) |
| `GET /api/orders?status=&size=&cursor=` | order | 회원 | `OrderQueryWebAdapter` | 200 `items[]` · `nextCursor` (자기 주문만). 순서 · 페이지는 §5.5 "주문 찾기". 주문 줄에 `imageUrl` |
| `GET /api/orders/{orderId}` | order | 회원 | `OrderQueryWebAdapter` | 200 (자기 주문만). 주문 줄에 `imageUrl`. `REJECTED`이면 `shortages[]` (§5.5 "모자란 상품") |
| `POST /api/orders/{orderId}/cancel` | order | 회원 | `OrderCommandWebAdapter` | 200 `CANCELLED` |
| `POST /api/payments` (`Idempotency-Key`) | payment | 회원 | `PaymentCommandWebAdapter` | 200 `APPROVED` · `DECLINED` |
| `GET /api/payments?orderId=` | payment | 회원 | `PaymentQueryWebAdapter` | 200 |
| `GET /api/shipments?orderId=` | shipping | 회원 | `ShipmentQueryWebAdapter` | 200 |

**관리자 API**: `/api/admin/**`이다. gateway가 `scope`에 `ADMIN`이 있는 토큰만 통과시키므로 인증은 모두 관리자다.

| 메서드 · 경로 | 서비스 | WebAdapter | 응답 |
|---|---|---|---|
| `POST /api/admin/categories` | catalog | `CategoryAdminCommandWebAdapter` | 201 `categoryId` (`parentId` 없으면 대분류. 이름 1~30자) |
| `PATCH /api/admin/categories/{categoryId}` | catalog | `CategoryAdminCommandWebAdapter` | 200 (이름을 바꾼다) |
| `POST /api/admin/categories/{categoryId}/deactivate` | catalog | `CategoryAdminCommandWebAdapter` | 200 `INACTIVE` (이미 비활성이면 그대로 200) |
| `GET /api/admin/categories` | catalog | `CategoryAdminQueryWebAdapter` | 200 비활성을 포함한 분류의 나무. 분류마다 `status` (아래 "`catalog` 관리자 조회의 응답") |
| `POST /api/admin/products/images` (`multipart/form-data`) | catalog | `ProductAdminCommandWebAdapter` | 201 `imageUrl` · `contentType` · `size`. 파일 파트 `file`. JPEG · PNG · WebP, 2MiB까지 (§5.2 "상품 이미지 올리기") |
| `POST /api/admin/products` | catalog | `ProductAdminCommandWebAdapter` | 201 `DRAFT` (`categoryId` 필수, 활성 소분류. 이름 1~100자, 설명 0~1,000자. `imageUrl`은 선택이고 올려 받은 주소나 밖의 주소다) |
| `POST /api/admin/products/{productId}/publish` | catalog | `ProductAdminCommandWebAdapter` | 200 `PUBLISHED` (이미 공개됐으면 아무것도 바꾸지 않고 그대로 200. §8.1) |
| `GET /api/admin/products?status=&size=&cursor=` | catalog | `ProductAdminQueryWebAdapter` | 200 `items[]` · `nextCursor` (`DRAFT` 포함). 순서 · 페이지는 §5.2 "관리자의 상품 목록". 행은 공개 목록의 행에 `status`를 더한 것이다 (아래 "`catalog` 관리자 조회의 응답") |
| `POST /api/admin/inventory/{productId}/receipts` (`Idempotency-Key`) | inventory | `StockItemAdminCommandWebAdapter` | 200 입고 뒤의 가용 · 예약. 본문은 입고 수량(`quantity`, 1 이상). 재고 행이 없으면 404 `PRODUCT_NOT_FOUND` (아래 "`inventory`의 요청과 응답") |
| `GET /api/admin/inventory/{productId}` | inventory | `StockItemAdminQueryWebAdapter` | 200 가용 · 예약. 재고 행이 없으면 404 `PRODUCT_NOT_FOUND` |
| `GET /api/admin/inventory?productIds=` | inventory | `StockItemAdminQueryWebAdapter` | 200 `items[]`(`productId` · 가용 · 예약). 상품 ID 1~50개, 재고 행이 없는 상품은 싣지 않는다. §5.3 "재고 여러 건 조회" |
| `POST /api/admin/shipments/{shipmentId}/ship` | shipping | `ShipmentAdminCommandWebAdapter` | 200 `SHIPPED`. 본문은 송장 번호(`trackingNo`, §3의 `TrackingNo`) |
| `POST /api/admin/shipments/{shipmentId}/deliver` | shipping | `ShipmentAdminCommandWebAdapter` | 200 `DELIVERED` |
| `GET /api/admin/shipments?status=&size=&cursor=` | shipping | `ShipmentAdminQueryWebAdapter` | 200 `items[]` · `nextCursor` (모든 회원의 배송). 행에 배송 줄 `lines[]`. 순서 · 페이지는 §5.7 "관리자의 배송 목록" |

**서비스 내부 조회**: `/internal/**`이다. gateway에 열지 않고 조회만 있다 (§4).

| 메서드 · 경로 | 서비스 | 부르는 곳 | WebAdapter |
|---|---|---|---|
| `GET /internal/carts/{userId}` | cart | order (주문 접수) | `CartInternalQueryWebAdapter` |
| `GET /internal/products?size=&cursor=` | catalog | display (상품 사본 채우기, M5. 응답 · 순서는 F002 §6) | `ProductInternalQueryWebAdapter` |

**응답 본문**

본문은 JSON 객체 하나이고 칸은 `data`와 `error` 둘이다. 성공(2xx)이면 `data`에 값이 있고 `error`는 `null`이다. 실패면 `data`가 `null`이고 `error`에 `code`(아래 "오류"의 코드)와 `message`(사람이 읽는 설명)가 있다. 클라이언트는 `code`로 판단하고 `message`의 글자에 기대지 않는다. 값이 없는 칸은 빼지 않고 `null`로 싣는다. 시각은 UTC ISO-8601 문자열(`2026-12-04T02:00:00Z`)이고 금액은 원 단위 정수다.

**`user`의 요청과 응답** (`data`의 모양)

가입과 로그인의 요청 본문은 같다: `email`(문자열) · `password`(문자열). 둘 다 필수다. §3의 `Email` · `RawPassword`로 만들 수 없는 값은 400 `INVALID_REQUEST`다. 로그인도 같은 규칙으로 본다.

| 요청 | 칸 | 타입 | 뜻 |
|---|---|---|---|
| `POST /api/auth/signup` | `userId` | 문자열 | 새 회원의 `UserId` |
| `POST /api/auth/login` | `accessToken` | 문자열 | 접근 토큰. `Authorization: Bearer`로 보낸다 |
| `POST /api/auth/login` | `expiresAt` | 문자열 (시각) | 토큰이 만료되는 시각. 토큰의 `exp`와 같다 |
| `GET /api/users/me` | `userId` | 문자열 | `UserId` |
| `GET /api/users/me` | `email` | 문자열 | 정규화된 이메일 |
| `GET /api/users/me` | `role` | 문자열 | `USER` · `ADMIN` |

- 가입은 토큰을 주지 않는다. 가입 응답에 역할도 싣지 않는다.
- 로그인 응답에 역할을 싣지 않는다. 역할은 `GET /api/users/me`로 읽는다.
- 없는 이메일과 틀린 비밀번호는 같은 401 `LOGIN_FAILED`다. 응답으로 둘을 가르지 않는다.
- 이미 가입한 이메일의 가입은 409 `EMAIL_DUPLICATED`다. 가입은 `Idempotency-Key`를 받지 않으므로 같은 가입을 다시 보내도 409다.
- `GET /api/users/me`는 `X-User-Id`의 회원을 준다. 그 회원의 행이 없으면 404 `USER_NOT_FOUND`다. 비밀번호 해시와 감사 값은 싣지 않는다.

**`catalog` 공개 조회의 응답** (`data`의 모양)

`GET /api/categories`: 대분류의 배열이다. 분류 하나는 아래 칸을 갖고, `children`에 아래 분류가 같은 모양으로 들어 있다 (나무). 활성 분류만 싣는다. 비활성화가 아래에서 위로만 되므로(§2) 실린 분류의 위쪽은 모두 활성이다. 형제는 만든 순서(`created_at` 오름차순, 동률이면 `category_id` 오름차순)로 놓는다. 분류가 하나도 없으면 빈 배열이다.

| 칸 | 타입 | `null` | 뜻 |
|---|---|---|---|
| `categoryId` | 문자열 | 아니다 | `CategoryId` |
| `name` | 문자열 | 아니다 | 분류 이름 |
| `depth` | 정수 | 아니다 | 1 · 2 · 3 |
| `parentId` | 문자열 | 대분류만 `null` | 상위 분류의 `categoryId` |
| `children` | 배열 | 아니다 | 아래 활성 분류. 소분류는 빈 배열 |

`GET /api/products`: `items`(행의 배열)와 `nextCursor`(문자열, 마지막 페이지면 `null`)다. 맞는 상품이 없으면 `items`가 빈 배열이고 `nextCursor`가 `null`이다. 행은 아래 칸을 갖는다. 설명(`description`)은 싣지 않는다.

| 칸 | 타입 | `null` | 뜻 |
|---|---|---|---|
| `productId` | 문자열 | 아니다 | `ProductId` |
| `categoryId` | 문자열 | 아니다 | 상품이 붙은 소분류 |
| `name` | 문자열 | 아니다 | 상품 이름 |
| `price` | 정수 | 아니다 | 원 |
| `imageUrl` | 문자열 | 이미지가 없으면 `null` | `ImageUrl` |
| `publishedAt` | 문자열 (시각) | 아니다 | 공개 시각 |

`GET /api/products/{productId}`: 상품 하나다. 목록의 행과 같은 칸에 `description`(문자열, `null`이 아니다)이 더해진다.

- 분류를 주지 않은 목록과 상세는 분류의 상태를 보지 않는다. 분류가 비활성이 돼도 공개된 상품은 판매 상태가 그대로이기 때문이다 (§2). `categoryId`를 준 목록만 활성 소분류의 상품으로 좁힌다 (§5.2 "분류로 상품 찾기").
- `categoryId`가 가리키는 분류가 없거나 비활성이면 404 `CATEGORY_NOT_FOUND`다. 빈 목록이 아니다.
- 없는 상품과 공개되지 않은(`DRAFT`) 상품의 상세는 404 `PRODUCT_NOT_FOUND`다.
- 형식이 틀린 `categoryId` · `productId`(§3의 값 타입으로 만들 수 없는 값)는 400 `INVALID_REQUEST`다. 틀린 `sort` · `size` · `q` · `cursor`도 같다 (§5.2). 다른 `sort`로 받은 `cursor`는 풀 수 없는 `cursor`다.
- `q`는 서버가 앞뒤 공백을 지운다. 지운 뒤 비면 보내지 않은 것과 같다 (§5.2).

**`catalog` 관리자 조회의 응답** (`data`의 모양)

공개 조회의 모양에 상태(`status`)만 더한다. 조회라 `X-User-Id`를 쓰지 않는다. 감사 값(`created_at` · `created_by` · `updated_at` · `updated_by`)은 싣지 않는다 ([ADR-0016](../adr/0016-audit-columns-on-human-edited-tables.md)).

`GET /api/admin/categories`: 대분류의 배열이고 나무의 모양과 형제의 순서는 `GET /api/categories`와 같다. 비활성 분류도 싣는다. 분류 하나는 아래 칸을 갖는다. 분류가 하나도 없으면 빈 배열이다.

| 칸 | 타입 | `null` | 뜻 |
|---|---|---|---|
| `categoryId` | 문자열 | 아니다 | `CategoryId` |
| `name` | 문자열 | 아니다 | 분류 이름 |
| `depth` | 정수 | 아니다 | 1 · 2 · 3 |
| `parentId` | 문자열 | 대분류만 `null` | 상위 분류의 `categoryId` |
| `status` | 문자열 | 아니다 | `ACTIVE` · `INACTIVE` |
| `children` | 배열 | 아니다 | 아래 분류 (비활성 포함). 소분류는 빈 배열 |

- 비활성 시각(`deactivated_at`)은 싣지 않는다.
- 비활성화가 아래에서 위로만 되므로(§2) 비활성 분류의 `children`은 모두 비활성이다.

`GET /api/admin/products`: `items`(행의 배열)와 `nextCursor`(문자열, 마지막 페이지면 `null`)다. 맞는 상품이 없으면 `items`가 빈 배열이고 `nextCursor`가 `null`이다. 행은 공개 목록의 행에 `status`를 더한 것이다. 설명(`description`)은 싣지 않는다.

| 칸 | 타입 | `null` | 뜻 |
|---|---|---|---|
| `productId` | 문자열 | 아니다 | `ProductId` |
| `categoryId` | 문자열 | 아니다 | 상품이 붙은 소분류 |
| `name` | 문자열 | 아니다 | 상품 이름 |
| `price` | 정수 | 아니다 | 원 |
| `imageUrl` | 문자열 | 이미지가 없으면 `null` | `ImageUrl` |
| `status` | 문자열 | 아니다 | `DRAFT` · `PUBLISHED` |
| `publishedAt` | 문자열 (시각) | `DRAFT`이면 `null` | 공개 시각 |

- 순서를 정하는 등록 시각(`created_at`)은 감사 값이라 행에 싣지 않는다. 커서 안에만 들어 있다 (§5.2 "관리자의 상품 목록").
- 분류의 상태를 보지 않는다. 비활성 분류에 붙은 상품도 나온다.
- 틀린 `status` · `size` · `cursor`는 400 `INVALID_REQUEST`다. 받지 않는 쿼리(`categoryId` · `q` · `sort`)는 무시한다. 다른 `status`로 받은 `cursor`는 오류가 아니다 (§5.2 "관리자의 상품 목록").

**`inventory`의 요청과 응답** (`data`의 모양)

입고의 요청 본문은 `quantity`(정수) 하나이고 필수다. 0 이하의 값은 400 `INVALID_REQUEST`다 (§5.3). 경로의 `productId`가 `ProductId`로 만들 수 없는 값일 때도 같다 (재고 조회도 같다).

입고와 재고 조회 둘은 같은 모양의 재고를 준다. 입고와 상품 하나의 조회는 `data`가 재고 하나이고, 여러 건 조회는 `data.items[]`의 항목이 재고다.

| 칸 | 타입 | `null` | 뜻 |
|---|---|---|---|
| `productId` | 문자열 | 아니다 | `ProductId` |
| `availableQuantity` | 정수 | 아니다 | 가용 재고. 주문이 잡을 수 있는 수량 |
| `reservedQuantity` | 정수 | 아니다 | 예약 재고. 결제 대기 주문이 잡아 둔 수량 |

- 입고의 응답은 그 트랜잭션이 primary에서 읽은 수량이다. 같은 멱등 키로 다시 온 입고는 다시 더하지 않고 지금 수량을 준다 (아래 "멱등"). 그 사이 예약 · 다른 입고가 있었으면 처음 응답과 다르다.
- 재고 조회는 replica에서 읽어 방금 한 입고보다 늦을 수 있다 (아래 "조회의 지연"). 입고 직후의 화면은 입고 응답의 수량을 쓴다.
- 재고 행은 `catalog.product.published.v1`을 받아야 생긴다 (§8.1). 공개 직후의 입고 · 조회는 그 이벤트가 닿기 전이면 404 `PRODUCT_NOT_FOUND`다. 지연이지 오류가 아니다 (§4-4).
- 입고 수량에 상한은 없다. 입고로 가용 재고가 `Long`을 넘는 경우는 다루지 않는다 (`ArithmeticException`, 500).
- 원장(`stock_event`)을 읽는 API는 M1에 없다.

**오류**

| HTTP | 코드 예 | 언제 |
|---|---|---|
| 400 | `INVALID_REQUEST` | VO로 만들 수 없는 값 (규칙에 어긋난 이메일 · 비밀번호 · 배송지 · 분류 이름 · 상품 이름 · 상품 설명 · 송장 번호 · 입고 수량 · 멱등 키 포함, §3). 목록의 틀린 `sort` · `status` · `size` · `q` · `cursor`, 재고 여러 건 조회의 틀린 `productIds`도 여기다 (§5.2 · §5.3 · §5.5 · §5.7) |
| 400 · 404 · 405 … | HTTP status 이름 (`BAD_REQUEST` · `NOT_FOUND` · `METHOD_NOT_ALLOWED` …) | 프레임워크가 낸 오류: 필수 헤더 누락, 읽을 수 없는 본문, 지원하지 않는 `X-API-Version`(ADR-0006), 없는 경로 · 메서드 |
| 401 | - | 토큰 없음 · 만료 (gateway) |
| 401 | `LOGIN_FAILED` | 로그인 실패 (`user`). 없는 이메일과 틀린 비밀번호를 가르지 않는다 |
| 403 | - | 관리자 경로에 회원 토큰 (gateway) |
| 404 | `PRODUCT_NOT_FOUND` · `CATEGORY_NOT_FOUND` · `ORDER_NOT_FOUND` · `SHIPMENT_NOT_FOUND` · `USER_NOT_FOUND` | 없거나 남의 것. 토큰의 회원 행이 없는 `GET /api/users/me`(`USER_NOT_FOUND`)도 여기다. 공개 조회에서 비활성 분류는 없는 것과 같다. 공개되지 않은 상품의 입고(`PRODUCT_NOT_FOUND`), 결제 대상이 없는 주문의 결제(`ORDER_NOT_FOUND`)도 여기다 |
| 409 | `INVALID_ORDER_STATE` · `INVALID_SHIPMENT_STATE` · `PAYMENT_NOT_ALLOWED` · `CATEGORY_NAME_DUPLICATED` · `CATEGORY_HAS_ACTIVE_CHILDREN` · `EMAIL_DUPLICATED` | 지금 상태에서 할 수 없는 일 (`READY`가 아닌 배송의 출고, `SHIPPED`가 아닌 배송의 배송 완료 포함, 이미 가입한 이메일의 가입 포함) |
| 422 | `CART_EMPTY` · `CART_LINE_LIMIT` · `IDEMPOTENCY_KEY_REUSED` · `PRODUCT_NOT_ORDERABLE` · `CATEGORY_NOT_LEAF` · `CATEGORY_INACTIVE` · `CATEGORY_DEPTH_EXCEEDED` · `IMAGE_TYPE_NOT_SUPPORTED` · `IMAGE_TOO_LARGE` | 규칙 위반 |
| 503 | `CART_UNAVAILABLE` · `IMAGE_STORAGE_UNAVAILABLE` | 주문 접수 중 장바구니 조회 실패. 상품 이미지를 저장소에 쓰지 못함 |
| 500 | `INTERNAL_ERROR` | 처리하지 못한 예외 |

아래 둘은 status만 여기서 정한다. 코드 이름은 그 서비스의 `<Svc>ErrorCode`를 만드는 단계에서 짓고 위 표에 더한다.

| 경우 | 서비스 | HTTP |
|---|---|---|
| 공개되지 않은 상품 담기 (사본이 없다) | cart | 404 |
| 주문 금액 상한 초과 · 금액 계산 넘침 (§2) | order | 422 |

**분류 오류 (`CatalogErrorCode`)**

| 코드 | HTTP | 언제 |
|---|---|---|
| `CATEGORY_NOT_FOUND` | 404 | 분류가 없다. 상품 등록 · 분류 생성에서 가리킨 분류가 없을 때도 같다. 공개 조회에서는 비활성 분류도 여기에 든다 |
| `CATEGORY_NOT_LEAF` | 422 | 상품을 대 · 중분류에 등록하려 했다 |
| `CATEGORY_INACTIVE` | 422 | 비활성 분류에 상품을 등록 · 공개하거나, 그 아래에 분류를 만들거나, 이름을 바꾸려 했다 |
| `CATEGORY_DEPTH_EXCEEDED` | 422 | 소분류 아래에 분류를 만들려 했다 |
| `CATEGORY_HAS_ACTIVE_CHILDREN` | 409 | 아래에 활성 분류가 남은 분류를 비활성화하려 했다 |
| `CATEGORY_NAME_DUPLICATED` | 409 | 같은 상위 분류 아래에 같은 이름이 있다 (생성 · 이름 변경) |

**상품 이미지 오류 (`CatalogErrorCode`)**

| 코드 | HTTP | 언제 |
|---|---|---|
| `IMAGE_TYPE_NOT_SUPPORTED` | 422 | 올린 파일이 JPEG · PNG · WebP가 아니다 (앞머리의 서명으로 판정) |
| `IMAGE_TOO_LARGE` | 422 | 올린 파일이 2MiB를 넘는다 |
| `IMAGE_STORAGE_UNAVAILABLE` | 503 | 오브젝트 저장소에 쓰지 못했다. 다시 올리면 된다 |

- 결제 거절은 오류가 아니다. 200에 `DECLINED`와 사유를 담는다.

**멱등 (`Idempotency-Key`)**

같은 키로 다시 온 요청은 새로 처리하지 않고 처음 만든 것을 돌려준다. 요청 본문을 따로 저장하지 않으므로, 같은 요청인지는 저장된 값으로 비교한다. 다르면 422 `IDEMPOTENCY_KEY_REUSED`.

| 요청 | 키의 범위 | 비교하는 값 | 같으면 돌려주는 것 |
|---|---|---|---|
| `POST /api/orders` | (회원, 키): `orders` UNIQUE | 배송지 (`recipient_name` · `recipient_phone` · `address`) | 그 주문의 `orderId`와 지금 상태 |
| `POST /api/payments` | (회원, 키): `payment` UNIQUE | `order_id` · `card_last4` | 그 `payment` 행의 결과 (`APPROVED` · `DECLINED`) |
| `POST /api/admin/inventory/{productId}/receipts` | (상품, 키): `stock_event` UNIQUE (`event_type`, `ref_id`, `product_id`) | 수량 (`available_delta`) | 다시 더하지 않고 지금 수량 |

- 키의 값은 §3의 `IdempotencyKey`다. 서버는 값을 바꾸지 않고 그대로 비교한다.
- 입고의 키는 상품마다 따로다. 같은 키를 다른 상품의 입고에 쓰면 서로 다른 입고다.
- 키는 행이 생긴 요청에만 남는다. 거절된 요청(404 · 409 · 422 · 503)은 키를 남기지 않으므로 같은 키로 다시 보내면 새로 처리한다.
- 결제는 카드 번호 전체를 저장하지 않아 끝 네 자리까지만 비교한다. 모의 PG가 끝 네 자리만 보므로(§2) 결과가 달라지지 않는다.
- 같은 키의 요청 둘이 동시에 오면 한쪽은 UNIQUE 위반으로 실패한다. 제약 이름으로 판별하고(`ConstraintViolations`) 먼저 들어간 행을 다시 읽어 위 표대로 답한다.

**조회의 지연**

- 조회(`GET`)는 읽기 replica에서 읽어 최신 쓰기보다 늦을 수 있다 (ADR-0010). 평소 수십 ms, 복제가 밀리면 더 늦다.
- 쓰기 요청의 응답(`201 userId` · `202 orderId` 등)은 primary에서 만든 값이라 최신이다. 방금 쓴 것을 곧바로 `GET` 하면 이전 상태나 404가 올 수 있으니 클라이언트는 쓰기 응답의 값을 쓰거나 다시 조회한다.
- primary에서 읽는 조회는 둘이다: 서비스 내부 조회(`/internal/**`, 명령 처리 안의 조회)와 `GET /api/carts/me`(담기 · 빼기 직후에 여는 화면). 엔드포인트별 연결은 ADR-0010의 표다.

## 7. 이벤트 계약

- **토픽 이름**은 `commerce.<context>.<subject>.<event>.v<N>`이다. 공유 브로커에서 다른 저장소와 겹치지 않게 `commerce.`를 붙인다 (ADR-0008). 정식 이름은 아래 표와 `CommerceTopics`다. 표 밖의 본문 · 그림에서는 `commerce.`를 떼고 쓰고(`order.order.placed.v1`), 문맥이 분명하면 `order.placed` · `placed`처럼 줄인다.
- **값**은 JSON envelope(`eventId`, `eventType`, `schemaVersion`, `occurredAt`, `producer`, `payload`)다. `eventType`은 토픽에서 `.v<N>`을 뺀 것이고(`commerce.order.order.placed`) `schemaVersion`은 그 `N`이다. 페이로드는 `libs/contracts`의 `<Event>V1`이다.
- **`eventId`**는 `EventIds`가 아래 표의 규칙으로 만든다. 모두 64자 이하다.
- DB 변경과 함께 나가는 이벤트는 **전부 outbox를 거친다** (ADR-0005).
- **컨슈머 그룹**은 `commerce-<svc>-service`다 (예: `commerce-inventory-service`, ADR-0008).
- **멱등 기록** `processed_event(consumer, event_id)`의 `consumer`는 `<서비스 이름>.<리스너 이름>`이고, 리스너 이름은 토픽의 `<subject>-<event>`다 (예: `inventory-service.order-placed`). 한 번 정한 값은 바꾸지 않는다.

| 토픽 | 파티션 | 발행 | 소비 | 키 | `eventId` | payload 요지 |
|---|---|---|---|---|---|---|
| `commerce.catalog.product.published.v1` | 3 | catalog | inventory, cart, order, display | `productId` | `product-published:<productId>` | `productId`, `name`, `price`, `imageUrl`(없으면 `null`), `categoryId`, `publishedAt` |
| `commerce.order.order.placed.v1` | 6 | order | inventory | `orderId` | `order-placed:<orderId>` | `orderId`, `userId`, `lines[]`(`productId`, `quantity`) |
| `commerce.inventory.reservation.reserved.v1` | 6 | inventory | order | `orderId` | `reservation-reserved:<orderId>` | `orderId`, `reservedAt` |
| `commerce.inventory.reservation.rejected.v1` | 6 | inventory | order | `orderId` | `reservation-rejected:<orderId>` | `orderId`, `reason`(`OUT_OF_STOCK` · `UNKNOWN_PRODUCT`), `shortages[]`(`productId`, `requested`, `available`). 담는 줄은 §8.2 |
| `commerce.order.order.confirmed.v1` | 6 | order | payment, cart | `orderId` | `order-confirmed:<orderId>` | `orderId`, `userId`, `totalAmount`, `paymentDeadline`, `productIds[]`, `placedAt` |
| `commerce.payment.payment.approved.v1` | 6 | payment | order | `orderId` | `payment-approved:<orderId>` | `paymentId`, `orderId`, `amount`, `approvedAt` |
| `commerce.payment.payment.declined.v1` | 6 | payment | order | `orderId` | `payment-declined:<paymentId>` | `paymentId`, `orderId`, `reason`(`INSUFFICIENT_FUNDS` · `CARD_EXPIRED`), `declinedAt` |
| `commerce.order.order.paid.v1` | 6 | order | inventory, shipping, display | `orderId` | `order-paid:<orderId>` | `orderId`, `userId`, `lines[]`(`productId`, `quantity`, `productName`, `imageUrl`(없으면 `null`)), `recipientName`, `recipientPhone`, `address`, `paidAt` |
| `commerce.order.order.cancelled.v1` | 6 | order | inventory, payment | `orderId` | `order-cancelled:<orderId>` | `orderId`, `userId`, `reason`(`USER_REQUESTED` · `PAYMENT_EXPIRED`), `cancelledAt` |
| `commerce.shipping.shipment.shipped.v1` | 6 | shipping | order | `orderId` | `shipment-shipped:<shipmentId>` | `shipmentId`, `orderId`, `trackingNo`, `shippedAt` |
| `commerce.shipping.shipment.delivered.v1` | 6 | shipping | order | `orderId` | `shipment-delivered:<shipmentId>` | `shipmentId`, `orderId`, `deliveredAt` |

**파티션 키의 이유**

- 주문 흐름의 이벤트는 모두 `orderId`로 묶는다. 한 주문의 사가가 토픽마다 한 파티션에서 순서대로 처리된다.
- 토픽이 다르면 순서가 보장되지 않는다. 그때의 규칙은 아래 "토픽 사이의 순서"다.
- 여러 주문이 같은 상품 재고를 동시에 잡는 경쟁은 파티션이 아니라 `stock_item` 행 잠금과 조건부 UPDATE가 막는다 (§5.3).
- 상품은 `productId`로 묶는다.
- **파티션 수는 늘리지 않는다.** 정본은 `CommerceTopics.PARTITIONS`이고 `infra/kafka/topics.txt`를 거기서 만든다.

**토픽 사이의 순서**

한 소비자가 같은 주문의 이벤트를 두 토픽에서 받으면 나간 순서와 다르게 처리할 수 있다. 대부분은 각 이벤트가 앞 단계를 **받은 뒤에만** 나가기 때문에 꼬이지 않는다.

- `inventory`: `order.cancelled` · `order.paid`는 `order`가 `reservation.reserved`를 받은 뒤(`AWAITING_PAYMENT`)에만 나가고, 그 `reserved`는 `inventory`가 `order.placed`를 처리한 결과다. 확정 · 해제를 받을 때 예약이 늘 먼저 있다.
- `order`: `payment.approved` · `declined`는 `order`가 낸 `order.confirmed`의 결과이고, `shipment.shipped`는 `order`가 낸 `order.paid`의 결과다.
- `inventory`가 `product.published`보다 `order.placed`를 먼저 받으면 `UNKNOWN_PRODUCT`로 거절한다 (§8.2). 지연이지 오류가 아니다 (§4-4).
- `order`가 `payment.declined`를 `approved` · 취소 뒤에 받으면 `order_event`의 순서만 바뀐다. 상태는 바뀌지 않는다.

앞 단계를 기다려야 하는 짝은 둘이다. 둘 다 같은 발행자가 다른 토픽으로 차례로 낸 이벤트다.

| 소비자 | 먼저 나간 것 | 뒤에 나간 것 | 뒤의 것이 먼저 오면 |
|---|---|---|---|
| `payment` | `order.confirmed` | `order.cancelled` | 닫을 `payable_order`가 없다 |
| `order` | `shipment.shipped` | `shipment.delivered` | 주문이 아직 `PAID`다 |

조건부 UPDATE가 0행이면 소비자는 지금 상태를 보고 넷 중 하나로 처리한다.

| 지금 상태 | 뜻 | 처리 |
|---|---|---|
| 그 전이가 이미 됐거나 더 뒤 상태다 | 이미 지났다 (재처리, 다른 전이가 먼저 됐다) | 아무것도 바꾸지 않고 `processed_event`를 쓰고 ack한다 |
| 위 표의 짝에서 앞 단계가 아직 반영되지 않았다 | 앞 단계 전이다 | ack하지 않고 재시도한다. DLT로 보내지 않는다 |
| `CANCELLED` 주문에 `payment.approved`가 왔다 | 늦은 승인이다 (§8.3) | 상태는 그대로 두고 `order_event`(`PAYMENT_AFTER_CANCEL`)와 `processed_event`를 같은 트랜잭션에 쓰고 ack한다 |
| 그 밖 (예: `PENDING` 주문에 `shipped`) | 올 수 없는 이벤트다 | 계약 위반이다. DLT로 보낸다 |

- 앞 단계 이벤트는 outbox에 먼저 적혔고 relay가 `id` 순으로 ack를 기다리며 보내므로(ADR-0005) 이미 브로커에 있다. 기다림은 소비 지연만큼이다. 앞 단계가 DLT에 있으면 그 파티션은 재처리할 때까지 멈춘다. 조용히 건너뛰는 것보다 멈춘 것이 지연(lag)으로 드러나는 쪽을 고른다 (§9-11).
- `payment`가 기다리는 사이에 `confirmed`가 먼저 처리돼 `payable_order`가 잠깐 `OPEN`이 된다. 그 사이 승인된 결제는 "취소된 주문의 늦은 승인"이다 (§8.3).

분류는 상품의 소분류 ID(`categoryId`)만 싣는다. 분류로 맞춤상품을 고르는 `display`가 읽고(F002 §5.4 · §7), `inventory` · `cart` · `order`는 읽지 않는다. 필드가 없는 레코드는 `null`로 읽는다. 분류의 이름 · 나무 · 상태는 `catalog` 안의 값이라 싣지 않는다.

`order.order.paid.v1`의 `lines[]`는 주문 줄의 상품 이름(`productName`)과 대표 이미지(`imageUrl`)를 함께 싣는다. `shipping`이 배송 줄 사본을 만들어 관리자의 배송 목록에 무엇을 보내는지 보여 주는 데 쓴다 (§5.7). 값은 `order_line`에 고정된 것이다 (§9-7). `inventory` · `display`는 `productId` · `quantity`만 읽는다. `productName`이 없는 레코드는 `shipping`에서 계약 위반이다. `order.order.placed.v1`의 `lines[]`는 그대로 `productId` · `quantity`뿐이다.

대표 이미지는 싣는다. `cart`와 `order`가 장바구니 · 주문 줄을 보여 줄 때 `catalog`에 묻지 않고 사본의 `imageUrl`을 쓴다. `inventory`는 이 필드를 읽지 않는다. 필드가 없는 레코드는 `null`로 읽는다.

필드는 추가만 한다. 삭제 · 의미 변경은 `v{N+1}` 토픽이다. enum 값을 더하는 것은 하위 호환이 아니다. 소비자를 먼저 배포한다.

**DLT.** 소비하는 토픽마다 `{topic}.DLT`를 원본과 같은 파티션 수로 둔다.

- 재시도해도 결과가 같은 레코드 오류만 DLT로 간다. 역직렬화 실패 · 계약 위반은 바로, 그 밖의 레코드 오류는 지수 백오프로 재시도한 뒤에 간다.
- DB · 브로커 장애와 "앞 단계 전"(위)은 DLT로 보내지 않고, ack하지 않은 채 재시도한다 (§9-11).
- 사가 이벤트가 DLT로 가면 그 주문은 그 자리에 멈춘다. 예: `order.placed`가 가면 주문이 `PENDING`에, `inventory`의 `order.cancelled`가 가면 예약이 `RESERVED`에 남는다. DLT의 레코드를 원인을 고친 뒤 다시 처리해야 끝난다.
- M1은 DLT 적재를 지표로 세고 손으로 다시 넣는다. 건수는 kafka-exporter 지표(`topic=~"commerce\\..*\\.DLT"`)로 본다. 원인을 고쳐 배포한 뒤 DLT 레코드를 원본 토픽에 같은 key · value로 다시 넣는다. `eventId`가 같아 중복은 `processed_event`가 흡수한다. 재처리 도구와 경보는 M2다 (§12).

## 8. 흐름

### 8.1 상품 공개 · 입고

```mermaid
sequenceDiagram
  participant A as 관리자
  participant CA as catalog
  participant IN as inventory
  participant CT as cart
  participant OR as order
  A->>CA: POST /api/admin/categories (대 → 중 → 소)
  CA-->>A: 201 categoryId
  A->>CA: POST /api/admin/products (categoryId = 활성 소분류)
  CA->>CA: 분류 FOR SHARE · 활성 소분류인지 + product(DRAFT)
  CA-->>A: 201 DRAFT
  A->>CA: POST /api/admin/products/{id}/publish
  CA->>CA: 분류 FOR SHARE · 활성인지 + DRAFT → PUBLISHED + outbox (한 트랜잭션)
  CA-)IN: catalog.product.published.v1
  CA-)CT: catalog.product.published.v1
  CA-)OR: catalog.product.published.v1
  IN->>IN: stock_item(0, 0) + processed_event
  CT->>CT: product_copy(이름 · 가격 · 이미지) upsert + processed_event
  OR->>OR: product_copy upsert + processed_event
  A->>IN: POST /api/admin/inventory/{id}/receipts
  IN->>IN: available += q + stock_event(RECEIVE) (한 트랜잭션)
```

- 분류는 상품보다 먼저 있어야 한다. 대분류부터 차례로 만든다.
- 등록 뒤 공개 전에 분류가 비활성이 되면 공개는 422 `CATEGORY_INACTIVE`다. 공개된 뒤의 비활성화는 상품에 영향이 없다.
- 이미 공개된 상품을 다시 공개하면 200 `PUBLISHED`를 그대로 돌려주고 아무것도 바꾸지 않는다. 공개 시각(`published_at`)과 감사 컬럼(`updated_at` · `updated_by`)이 그대로이고 outbox에 적지 않으므로 `catalog.product.published.v1`은 상품마다 한 번만 나간다. 분류를 다시 보지 않으므로 공개 뒤 분류가 비활성이 된 상품도 200이다.
- 공개되지 않은 상품의 입고는 404다 (`stock_item`이 아직 없다).

### 8.2 장바구니 → 주문 → 재고 예약 → 결제 → 배송

```mermaid
sequenceDiagram
  participant U as 회원
  participant CT as cart
  participant OR as order
  participant IN as inventory
  participant PA as payment
  participant SH as shipping
  U->>CT: PUT /api/carts/me/lines/{productId}
  U->>OR: POST /api/orders (Idempotency-Key, 배송지)
  OR->>CT: GET /internal/carts/{userId}
  OR->>OR: 사본으로 검증 · 가격 고정 · 금액 계산 + orders(PENDING) + order_line + outbox
  OR-->>U: 202 PENDING
  OR-)IN: order.order.placed.v1
  alt 재고 충분
    IN->>IN: 줄마다 가용 → 예약 + reservation(RESERVED) + stock_event + outbox
    IN-)OR: inventory.reservation.reserved.v1
    OR->>OR: PENDING → AWAITING_PAYMENT, 결제 시한 + outbox
    OR-)PA: order.order.confirmed.v1
    OR-)CT: order.order.confirmed.v1
    PA->>PA: payable_order(OPEN)
    CT->>CT: 주문한 상품 중 접수 시각 뒤에 바뀌지 않은 줄을 지운다
    U->>PA: POST /api/payments (Idempotency-Key, orderId, 카드)
    PA->>PA: 모의 PG 승인 + payment(APPROVED) + payable_order PAID + outbox
    PA-->>U: 200 APPROVED
    PA-)OR: payment.payment.approved.v1
    OR->>OR: AWAITING_PAYMENT → PAID + outbox
    OR-)IN: order.order.paid.v1
    OR-)SH: order.order.paid.v1
    IN->>IN: 예약 → 판매 확정 (reserved -= q) + reservation COMMITTED
    SH->>SH: shipment(READY) + shipment_line
  else 예약 거절
    IN-)OR: inventory.reservation.rejected.v1
    OR->>OR: PENDING → REJECTED + 사유 + 모자란 상품(order_shortage)
  end
```

**주문 접수 (order)**: 1 · 4는 `read { }`, 3은 트랜잭션 밖의 HTTP 조회, 6만 `write { }`다 (ADR-0010). 6이 UNIQUE 위반이면 §6의 멱등 규칙으로 답한다.

먼저 요청의 배송지를 값 타입으로 만든다 (§3). 만들 수 없으면 400 `INVALID_REQUEST`이고 아래 단계로 가지 않는다.

1. 같은 (회원, `Idempotency-Key`)가 있으면 §6의 멱등 규칙대로 그 주문 또는 422를 돌려준다.
2. 접수 시각(`placed_at`)을 `Clock`에서 잡는다. 장바구니를 읽기 전에 잡아야, 읽은 뒤에 바뀐 장바구니 줄의 `updated_at`이 접수 시각보다 뒤가 된다 (두 서비스의 시계가 같을 때).
3. `cart`에서 장바구니를 읽는다 (timeout 명시). 실패하면 503 `CART_UNAVAILABLE`, 비었으면 422 `CART_EMPTY`.
4. 줄마다 `order`의 상품 사본을 찾는다. 사본이 없으면 422 `PRODUCT_NOT_ORDERABLE`. 단가는 사본의 가격이다 (장바구니의 가격이 아니다). 상품명과 대표 이미지도 사본의 값을 주문 줄에 적는다.
5. 순수 함수가 줄 금액 · 상품 금액 · 배송비 · 결제 금액을 계산한다. 계산이 넘치거나 결제 금액이 주문 금액 상한을 넘으면 422다 (§2).
6. `orders`(`PENDING`) · `order_line` · `order_event`(`PLACED`) · outbox(`order.order.placed.v1`)를 한 트랜잭션에 쓴다.

**재고 예약 (inventory, 한 트랜잭션)**: §5.3. 성공이면 `reservation`(`RESERVED`) · `reservation_line` · 줄마다 `stock_event`(`RESERVE`) · outbox(`reserved`), 거절이면 `processed_event` · outbox(`rejected`)만 쓴다. `stock_item`이 없는 상품(`product.published`가 아직 안 온 경우)이 하나라도 있으면 `UNKNOWN_PRODUCT`로 거절한다.

| `reason` | 언제 | `shortages[]`에 담는 줄 |
|---|---|---|
| `UNKNOWN_PRODUCT` | `stock_item`이 없는 상품이 하나라도 있다 | 모르는 상품만. `available = 0` |
| `OUT_OF_STOCK` | 상품은 모두 알고, 가용 재고가 모자란 줄이 있다 | 모자란 줄만. `available`은 그때의 가용 재고 |

`available = 0`이 "모르는 상품"인지 "재고 0"인지는 `reason`으로 구별한다.

**거절 반영 (order)**: `rejected`를 받으면 `PENDING → REJECTED`로 바꾸고 `reject_reason`을 적는다. 같은 트랜잭션에 `shortages[]`를 `order_shortage`에 넣는다 (§5.5 "모자란 상품"). 다음 이벤트는 나가지 않는다.

**결제 대기 (order)**: `reserved`를 받으면 `AWAITING_PAYMENT`로 바꾸고 `payment_deadline = reservedAt + 30분`을 적는다. 시한은 `inventory`가 예약한 시각에서 센다. 같은 트랜잭션에 outbox(`order.order.confirmed.v1`)를 쓰고, 페이로드에 접수 시각(`placedAt`)과 주문한 상품(`productIds[]`)을 싣는다.

**장바구니 비우기 (cart)**: `confirmed`를 받으면 그 회원의 줄 가운데 `productIds[]`에 있고 `updated_at <= placedAt`인 줄만 지운다.

- `updated_at > placedAt`인 줄은 남긴다. 접수 뒤에 다시 담거나 수량을 바꾼 줄이다. 접수 시각을 잡은 뒤 `order`가 장바구니를 읽기 전에 바뀐 줄도 여기에 든다. 그 줄은 주문에 들어갔지만 장바구니에 남는다 (지우지 않는 쪽으로 틀린다).
- 거절된 주문(`REJECTED`)은 `confirmed`가 나가지 않으므로 장바구니가 그대로 남는다.
- `placedAt`은 `order`의 시계, `updated_at`은 `cart`의 시계다. `cart`의 시계가 `order`보다 늦으면 그 차이 안에 다시 담은 줄이 지워질 수 있고, 빠르면 그 차이 안에 담아 주문한 줄이 남을 수 있다.

**결제 (payment, 한 트랜잭션)**

1. 같은 (회원, `Idempotency-Key`)가 있으면 §6의 멱등 규칙대로 처음 결과 또는 422를 돌려준다.
2. `payable_order`가 없거나 남의 것이면 404, `OPEN`이 아니거나 `Clock`의 지금이 시한을 지났으면 409 `PAYMENT_NOT_ALLOWED`. 요청 금액은 받지 않는다. `payable_order.amount`로 결제한다.
3. 모의 PG(순수 함수)가 승인 · 거절을 정한다.
4. 승인: `payable_order`를 `OPEN → PAID`로 조건부 UPDATE(0행이면 409), `payment`(`APPROVED`), outbox(`approved`). 거절: `payment`(`DECLINED`), outbox(`declined`). `payable_order`는 `OPEN`에 남는다.

**결제 반영 (order)**: `approved`를 받으면 `AWAITING_PAYMENT → PAID`, outbox(`order.order.paid.v1`). 주문이 이미 `CANCELLED`면 §8.3이다. `declined`는 `order_event`(`PAYMENT_DECLINED`)만 남기고 상태를 바꾸지 않는다.

**확정 (inventory)**: `paid`를 받으면 `reservation`을 `RESERVED → COMMITTED`로 바꾸고 줄마다 `reserved_quantity -= q`, `stock_event`(`COMMIT`).

**배송 (shipping → order)**: `paid`를 받으면 `shipment`(`READY`)와 배송 줄(`shipment_line`, `lines[]`의 사본)을 한 트랜잭션에 만든다 (§5.7). 관리자가 출고하면 `SHIPPED` + outbox(`shipped`) → `order`가 `PAID → SHIPPED`. 배송 완료하면 `DELIVERED` + outbox(`delivered`) → `order`가 `SHIPPED → DELIVERED`. `order`가 `delivered`를 `shipped`보다 먼저 받으면 재시도한다 (§7).

### 8.3 취소 · 만료

```mermaid
sequenceDiagram
  participant U as 회원
  participant OR as order
  participant IN as inventory
  participant PA as payment
  alt 회원 취소
    U->>OR: POST /api/orders/{id}/cancel
  else 결제 시한 만료
    OR->>OR: 만료 스캐너가 시한 + 유예가 지난 AWAITING_PAYMENT 를 찾는다
  end
  OR->>OR: AWAITING_PAYMENT → CANCELLED + 사유 + outbox (조건부 UPDATE)
  OR-)IN: order.order.cancelled.v1
  OR-)PA: order.order.cancelled.v1
  IN->>IN: 예약 → 가용 + reservation RELEASED + stock_event(RELEASE)
  PA->>PA: payable_order OPEN → CLOSED
```

- 회원 취소는 `AWAITING_PAYMENT`에서만 된다. 다른 상태면 409 `INVALID_ORDER_STATE`.
- **만료 스캐너**는 `order`에 하나 돈다. 주기마다 `status = 'AWAITING_PAYMENT' AND payment_deadline + 유예 < now` 인 주문을 찾아 주문마다 한 트랜잭션으로 취소한다. 유예는 5분이다 (`commerce.order.expiry-grace`). 만료 판정은 순수 함수이고 `Clock`을 주입받는다.
- 유예를 두는 이유: `payment`는 시한까지 결제를 받는다. 시한 직전에 승인된 결제의 이벤트가 `order`에 닿기 전에 만료가 먼저 일어나지 않게 한다.
- `payment`는 `order.cancelled`를 받아 `payable_order`를 닫는다. 받기 전에도 만료된 주문은 `payment`가 자기 `Clock`으로 시한을 보고 결제를 거절한다.

**취소 · 만료와 결제 승인이 겹칠 때 (M1의 알려진 예외)**

취소(`order` DB)와 승인(`payment` DB)은 따로 커밋된다. `order`의 조건부 UPDATE는 `order` 안에서 먼저 커밋된 쪽 하나만 통과시킬 뿐, `payment`의 승인을 막지 못한다. 그래서 둘 다 성공할 수 있다. 판정자는 그대로 둔다: 취소 · 만료는 `order`가, 승인은 `payment`가 정한다 (ADR-0003).

겹치는 조건은 둘이다.

| 경우 | 조건 |
|---|---|
| 만료 | `payment.approved`가 `시한 + 유예` 뒤에 `order`에서 처리된다. 시한 직전의 승인은 이벤트 지연이 유예(5분)만 넘어도, 그 전의 승인은 남은 시한 + 유예를 넘으면 겹친다. 지연에는 상한이 없고(§9-11: 브로커 장애, 소비 지연, DLT) 두 서비스의 시계 차이도 유예를 깎는다 |
| 회원 취소 | 취소와 결제가 서로의 이벤트가 닿기 전에 각각 커밋된다. 취소 직후 `payment`가 `order.cancelled`를 처리하기 전의 결제(`payable_order`가 아직 `OPEN`), 또는 승인 직후 `order`가 `payment.approved`를 처리하기 전의 취소다. 유예가 없다 |

- **결과**: 주문 `CANCELLED`, 예약 `RELEASED`, `payable_order` `PAID`, `payment` `APPROVED`. 결제는 승인, 주문은 취소, 재고는 해제로 남는다.
- **기록**: `order`는 늦게 온 `approved`에 상태를 바꾸지 않고 `order_event`(`PAYMENT_AFTER_CANCEL`)를 남긴 뒤 ack한다. `order.paid`는 나가지 않는다. `payment`는 `cancelled`를 받아도 `PAID`를 바꾸지 않는다.
- **감사 쿼리**: 결제가 `APPROVED`인데 주문이 `CANCELLED`인 주문을 찾는다. `commerce_payment`에서 `payment.status = 'APPROVED'`인 `order_id`를, `commerce_order`에서 `status = 'CANCELLED'`인 `order_id`를 뽑아 두 목록에 모두 있는 주문을 본다 (DB가 달라 쿼리 둘의 결과를 맞춘다). `PAYMENT_AFTER_CANCEL`이 있는 주문은 늘 이 집합에 든다. `order`가 `payment.approved`를 모두 소비했고 그 DLT가 비어 있으면 두 집합이 같다. 차이가 나는 주문은 승인 이벤트가 아직 닿지 않았거나 DLT에 있다.
- **환불**: 늦은 승인의 환불은 M2다 (§12). M1에서는 승인된 결제가 환불되지 않은 채 남는다.
- **화면**: 콘솔은 주문이 `CANCELLED`인데 그 주문의 결제 조회(`GET /api/payments?orderId=`)에 `APPROVED`가 있으면 "주문이 취소된 뒤 결제가 승인되었습니다. 환불은 준비 중입니다"라고 안내한다. 두 조회의 결과만으로 판단하므로 M1의 백엔드에 더하는 것은 없다.

## 9. 정합성 불변식

이 규칙이 깨지면 오류 없이 **재고나 돈이 생기거나 사라진다.** 리뷰에서 가장 먼저 본다. `CLAUDE.md` "가장 중요한 규칙 2"는 이 절의 요약이다. 어긋나면 이 절이 정본이다.

1. **재고 총량.** 상품마다 `available_quantity + reserved_quantity`는 입고(`RECEIVE`)로만 늘고 판매 확정(`COMMIT`)으로만 준다. 예약 · 해제는 둘 사이를 옮길 뿐이다. `stock_event`의 델타 합이 현재 수량과 같다.
2. **재고는 음수가 되지 않는다.** 수량 변경은 조건부 UPDATE와 CHECK 제약으로 막는다. 못 바꾸면 거절이다.
3. **한 값의 소유자는 한 서비스다.** 재고는 `inventory`, 주문 상태와 금액은 `order`, 결제 결과는 `payment`, 배송 상태는 `shipping`, 상품 · 분류는 `catalog`, 행사 · 기획전은 `display`만 바꾼다. 다른 서비스는 이벤트로 받아 사본만 가진다 (ADR-0003 · ADR-0012).
4. **재고를 잡지 않은 주문은 결제받지 않는다.** `order.order.confirmed`는 `inventory.reservation.reserved`를 받은 주문에만 나가고, `payment`는 `payable_order`가 `OPEN`인 주문만 결제한다. 취소 · 만료와 겹친 승인은 M1의 알려진 예외다 (§8.3).
5. **잡은 재고는 반드시 풀리거나 팔린다.** `reservation`은 `RESERVED`에서 `COMMITTED`(결제) 또는 `RELEASED`(취소 · 만료)로 끝난다. `AWAITING_PAYMENT` 주문은 결제되거나 시한 + 유예 뒤 만료된다. DLT로 간 사가 이벤트는 다시 처리해야 끝난다 (§7).
6. **금액은 계산으로만 정한다.** `line_amount = unit_price × quantity`, `items_amount = Σ line_amount`, `total_amount = items_amount + shipping_fee`. 승인된 결제 금액은 그 주문의 `total_amount`와 같고, 한 주문에 승인된 결제는 많아야 하나다.
7. **주문 가격은 고정이다.** 주문 줄의 단가는 접수 때 사본의 가격이고, 그 뒤 상품 가격이 바뀌어도 바뀌지 않는다.
8. **상태는 전이로만 바뀐다.** `orders` · `reservation` · `payment` · `shipment` · 원장 행은 지우지 않는다. 바뀐 이유는 흔적 표 `stock_event` · `order_event` · `shipment_event`에 남긴다. `reservation`의 전이는 `stock_event`(`RESERVE` · `RELEASE` · `COMMIT`, `ref_id = orderId`)가 흔적이고, `payment`는 시도마다 한 행을 넣고 고치지 않으므로 행이 흔적이다. `payable_order`는 사본이라 흔적을 두지 않는다. 사람이 직접 고치는 표(`category` · `product` · `app_user` · `cart_line`)는 흔적 표 대신 감사 컬럼에 마지막 변경의 시각과 행위자를 남긴다 (§5 "감사 컬럼", ADR-0016).
9. **멱등 ID는 결정적이다.** `eventId`는 §7의 규칙으로 만든다. 재처리 중복은 PK · UNIQUE와 `processed_event`가 흡수하고, 멱등 기록은 도메인 변경과 같은 트랜잭션이다.
10. **계산 함수는 순수 함수다**: 금액 · 배송비 계산, 재고 예약 판정, 결제 시한 · 만료 판정, 모의 PG 판정. I/O · 시계 · 난수를 직접 부르지 않는다. "현재 시각"은 `Clock` 주입.
11. **장애 시 건너뛰지 않는다.** DB에 쓰지 못하면 그 레코드를 ack하지 않고 재시도한다. 지연은 허용하되 이벤트 누락은 허용하지 않는다.

## 10. 마일스톤

| 마일스톤 | 목표 | 계획 |
|---|---|---|
| M0 | 골격 · 배선 · 이 문서 | [M0](../plan/M0-bootstrap.md) |
| M1 | 핵심 루프: 상품 공개 → 장바구니 → 주문 → 예약 → 결제 → 배송 완료, 취소 · 만료 | [M1](../plan/M1-core-loop.md) |
| M2 | 결제 후 취소 · 환불, 상품 수정(분류 변경 포함) · 가격 변경 · 판매 중지, §12의 넷 | - |
| M3 | 상품 옵션(SKU), 쿠폰, 부하 테스트 | - |
| M4 | 콘솔(프런트엔드). 더미 백엔드로 M1과 나란히 만든다 ([ADR-0011](../adr/0011-console-client-kmp-compose-html.md)) | [M4](../plan/M4-console.md) |
| M5 | 전시: `display-service`로 메인 화면의 행사 · 기획전 · 인기상품 · 실시간랭킹 · 맞춤상품 ([F002](F002-display-main.md), [ADR-0012](../adr/0012-display-service.md)) | [M5](../plan/M5-display.md) |

## 11. 하지 않는 것

- 실제 PG · 은행 · 택배사 연동. 카드 번호 전체 저장.
- 실제 개인정보. 배송지는 임의 값이다.
- 다중 통화 · 세금 · 수수료 · 포인트.
- 판매자가 여럿인 오픈마켓. 판매자는 관리자 하나다.
- 로그아웃 · 토큰 폐기 · 갱신 토큰, 비밀번호 변경 · 찾기, 이메일 인증, 회원 정보 수정 · 탈퇴, 역할 변경. 회원은 가입한 그대로다 (§5.1, ADR-0004).
- 로그인 시도 제한 · 계정 잠금, 로그인 응답 시간 맞추기(없는 이메일에도 해시를 비교해 걸리는 시간을 같게 하는 일). 가입의 409가 이미 그 이메일의 가입 여부를 알려 준다.
- 상품 이미지의 크기 변환 · 다시 인코딩 · 썸네일, 상품당 여러 장, 올린 그림의 삭제 · 교체 · 정리. 이미지는 올린 그대로 보관하고 상품에는 주소(URL) 하나만 붙는다.
- 전문 검색(형태소 분석 · 오타 보정 · 설명 검색 · 관련도 순)과 상품 목록의 인기순 · 추천순 정렬. 검색은 상품명 부분 일치, 정렬은 최신 · 가격뿐이다. 인기상품 · 맞춤상품은 상품 목록의 정렬이 아니라 메인 화면의 전시다 (F002).

## 12. M2로 미룬 것

M1이 알고 남겨 둔 것이다. 기능 범위(결제 후 취소 · 상품 수정 · 가격 변경 · 판매 중지)는 §10이다.

| # | 항목 | M1에서 | M2에서 |
|---|---|---|---|
| 1 | 늦은 승인의 환불 (§8.3) | `order_event`(`PAYMENT_AFTER_CANCEL`)로 남기고 감사 쿼리로 찾는다. 환불하지 않는다 | `payment`의 환불 흐름으로 닫는다 |
| 2 | 회원당 결제 대기 주문 수 상한 | 상한이 없다. 한 회원이 결제하지 않는 주문으로 재고를 결제 시한 동안 묶어 둘 수 있다 | 상한을 둔다 |
| 3 | `PENDING` 타임아웃 (§5.5) | 타임아웃이 없다. DLT를 다시 넣어 푼다 | 오래 머문 `PENDING` 주문을 끝내는 규칙을 둔다 |
| 4 | DLT 재처리 도구 · 경보 (§7) | 건수를 지표로 세고 손으로 다시 넣는다 | 재처리 도구와 경보를 둔다 |
