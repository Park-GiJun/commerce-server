# M1. 핵심 루프: 상품 공개 → 장바구니 → 주문 → 재고 예약 → 결제 → 배송

> 상태: 진행 중 (00 · 03) · 작성: 2026-12-04 · 근거: [F001](../design/F001-core-commerce-loop.md) · [ADR-0003](../adr/0003-order-saga-and-data-ownership.md) · [ADR-0004](../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0005](../adr/0005-outbox-relay.md) · [ADR-0010](../adr/0010-read-replica-for-query-api.md). 선행: M0

## 목표

**관리자가 공개 · 입고한 상품을 회원이 장바구니에 담아 주문하고, 재고가 잡히고, 결제하고, 배송 완료까지 간다. 결제하지 않은 주문은 만료돼 재고가 풀린다. 모든 단계에서 F001 §9의 불변식이 테스트로 지켜진다.**

## 완료 기준 (DoD)

- [ ] 분류(대 → 중 → 소) 생성 → 소분류에 상품 등록 · 공개 → 입고 → 담기 → 주문 → `AWAITING_PAYMENT` → 결제 승인 → `PAID` → 출고 → `DELIVERED`가 gateway 경유로 한 바퀴 돈다.
- [ ] 비활성 분류 · 대 · 중분류에는 상품을 등록 · 공개할 수 없고, 대 · 중분류로 조회하면 아래 소분류의 공개 상품이 모두 나온다 (F001 §2 · §5.2).
- [ ] 재고가 모자란 주문은 `REJECTED`이고 재고 · 장바구니가 그대로다.
- [ ] 결제 거절 뒤 다시 결제해 승인된다. 같은 주문에 승인은 하나뿐이다.
- [ ] 회원 취소와 결제 시한 만료가 재고를 풀고, `payment`가 `order.cancelled`를 받은 뒤의 결제는 409다. 그 전에 승인된 결제는 `order_event`(`PAYMENT_AFTER_CANCEL`)로 남는다 (F001 §8.3).
- [ ] 감사 쿼리: 상품마다 `available + reserved = Σ RECEIVE - Σ COMMIT`, `stock_event` 델타 합 = 현재 수량 (F001 §9-1).
- [ ] 같은 이벤트를 두 번 넣어도 수량 · 상태 · outbox 행 수가 그대로다 (서비스마다).

## 단계

| # | 파일 | 범위 | 서비스 |
|---|---|---|---|
| 00 | [M1/00-persistence-tables.md](M1/00-persistence-tables.md) | 표 정의: 마이그레이션 · Exposed `object` · 왕복 테스트 (catalog는 `product` · `category`) | 전부 |
| 01 | [M1/01-contracts-vo.md](M1/01-contracts-vo.md) | 공유 값 타입, 페이로드 11개, `EventIds` | contracts |
| 02 | M1/02-user.md | 가입 · 로그인 · 토큰 (관리자 이메일), `GET /api/users/me` | user |
| 03 | M1/03-catalog-inventory.md | 분류 생성 · 이름 변경 · 비활성화 · 조회, 상품 등록(분류 필수) · 공개 · 분류 필터, 재고 행 · 입고 · 재고 조회. gateway의 분류 라우트(`/api/categories/**` · `/api/admin/categories/**`)와 공개 경로 `GET /api/categories` (ADR-0004) | catalog · inventory |
| 04 | M1/04-cart-order.md | 상품 사본, 장바구니, 주문 접수(장바구니 조회), 주문 조회 | cart · order |
| 05 | M1/05-reservation.md | 재고 예약 · 거절, `AWAITING_PAYMENT` · `REJECTED`, 장바구니 비우기 | inventory · order · cart |
| 06 | M1/06-payment.md | 결제 대상, 모의 PG, 결제 API · 결제 조회, `PAID`, `payment.declined` → `order_event`(`PAYMENT_DECLINED`), 재고 확정 | payment · order · inventory |
| 07 | M1/07-shipping.md | 배송 생성 · 출고 · 완료 · 배송 조회, `SHIPPED` · `DELIVERED`, `delivered`가 `shipped`보다 먼저 올 때의 재시도 (F001 §7) | shipping · order |
| 08 | M1/08-cancel-expire.md | 회원 취소, 만료 스캐너, 재고 해제, 결제 대상 닫기, `cancelled`가 `confirmed`보다 먼저 올 때의 재시도 (F001 §7), 늦은 승인 `PAYMENT_AFTER_CANCEL` | order · inventory · payment |
| 09 | M1/09-verify.md | 감사 쿼리, 한 바퀴 확인 | 전부 |

단계 파일은 그 단계를 시작할 때 만든다. 진행 상황은 단계 파일에만 적는다. 각 단계는 그 서비스의 `<Svc>ErrorCode`, outbox relay · 멱등 소비 배선, 범위에 든 조회 API를 포함한다.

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

| # | 항목 | 어디에 | 막는 단계 |
|---|---|---|---|
| 1 | F001 · ADR-0003 확정. 둘 다 아직 `Proposed`이고 확정은 사용자가 정한다. 00의 catalog 표는 그 전에 시작했다 | F001 · ADR-0003 | 전부 |
| 2 | 장바구니를 비우는 시점 (F001 §12-2) | F001 §8.2 | 05 |

## M1에서 하지 않는 것

- 결제 후 취소 · 환불, 늦은 승인의 환불 — M2
- 가격 변경 · 판매 중지 — M2
- 상품의 분류 변경(상품 수정), 분류 이동 · 재활성화 · 정렬 순서 — M2
- 상품 옵션 · 쿠폰 — M3
- Redis · 캐시 — 필요가 측정되면
