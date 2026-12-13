# M4-06. gateway에 붙이기: `CommerceApi`의 HTTP 구현

> 근거: [F001 §6](../../design/F001-core-commerce-loop.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [ADR-0006](../../adr/0006-api-version-by-header.md) · [ADR-0004](../../adr/0004-jwt-es256-gateway-verification.md). 선행: 04 · 05, M1의 해당 API.
> 끝나면: 같은 화면이 gateway를 거쳐 한 바퀴 돈다. 화면 코드는 고치지 않는다.

## 단계

- [x] 1. `core`의 `gateway`: `HttpTransport` 포트, 응답을 읽는 `JsonReader`, `GatewayCommerceApi`의 조회 셋(`categories` · `products` · `product`). 경로 · 쿼리 · 헤더는 `contract`의 상수, `X-API-Version: 1`
- [x] 2. 백엔드 고르기: `BackendMode`(`demo` 기본 · `gateway`). 주소의 `?backend=gateway`가 `localStorage`의 `commerce-backend`에 남고 `?backend=demo`로 돌아간다. 두 구현을 섞지 않는다
- [x] 3. `web`: `fetch`로 구현한 `FetchTransport`, 개발 서버의 `/api` 프록시(→ `http://localhost:19600`, env `COMMERCE_GATEWAY_URL`)
- [x] 4. 연결되지 않은 기능은 요청을 보내지 않고 "아직 gateway에 연결되지 않은 기능입니다"로 답한다 (`GatewayText`)
- [ ] 5. 로그인 · 가입, 토큰 저장 · 만료, `Authorization` 헤더
- [ ] 6. 장바구니 · 주문 · 결제 · 배송 (`Idempotency-Key`)
- [ ] 7. 관리자: 분류 · 상품 · 재고 · 배송
- [ ] 8. 조회의 지연(F001 §6) 다루기
- [x] 9. 배포한 콘솔에서 gateway로 가는 길: 콘솔의 nginx가 `/api/**`를 gateway로 넘긴다 ([M4-07](07-deploy.md))

## 확인 기준

- `client/`에서 `./gradlew clean allTests :web:jsBrowserDistribution`이 통과한다.
- gateway 모드의 개발 서버 + 헤드리스 Chrome에서 분류 → 목록(검색 · 정렬 · 더 보기) → 상세가 gateway의 데이터로 그려지고, 요청마다 `X-API-Version: 1`이 실린다.
- 더미 모드는 그대로다. 아무것도 주지 않으면 더미로 뜬다.

## 직접 띄워 보기

백엔드를 먼저 띄운다 ([M1-03](../M1/03-catalog-inventory.md) "조회를 직접 띄워 보기"). 그다음:

```bash
cd client
./gradlew :web:jsBrowserDevelopmentRun --continuous
```

- gateway 모드: <http://localhost:19630/?backend=gateway>. 한 번 열면 이 브라우저에 남아, 그 뒤에는 주소에 붙이지 않아도 gateway로 간다.
- 더미로 돌아가기: <http://localhost:19630/?backend=demo>.
- gateway 모드에서는 아래의 "더미 백엔드로 동작합니다" 안내가 사라진다.

## 지금 gateway 모드에서 되는 것

| 화면 | 상태 |
|---|---|
| 분류 메뉴, 상품 목록(분류 · 검색 · 정렬 · 더 보기), 상품 상세 | gateway에서 읽는다 |
| 장바구니 · 주문서 · 주문 내역 · 관리자 | "아직 gateway에 연결되지 않은 기능입니다" |
| 로그인 | 더미 그대로다 (형식만 본다). 토큰을 받지 않는다 |
| 상품 그림 | 그림 파일이 콘솔에 있으면 보이고 없으면 자리 표시다. 시드의 `imageUrl`은 `/images/products/<slug>.webp`다 |

- 목록 행에는 `description`이 없다 (F001 §6). 화면 모델의 `Product.description`은 목록에서 빈 글자이고 상세에서만 채워진다.
- `mixed` 모드(운영 콘솔의 기본)에서는 위의 조회 셋에 더해 이벤트 · 기획전의 공개 조회가 gateway로 간다 ([M4-07](07-deploy.md) · [M5-10](../M5/10-verify.md)). 나머지는 더미다.
- 개발 서버는 `/api`를 gateway로 넘긴다. 브라우저는 같은 출처로 부르므로 gateway에 CORS 설정이 필요 없다.
