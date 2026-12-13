# M4-07. 콘솔 컨테이너와 공개 주소

> 근거: [ADR-0009](../../adr/0009-homeserver-deploy-registry-images.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [ADR-0013](../../adr/0013-product-image-upload-object-storage.md) · [deploy/README.md](../../../deploy/README.md). 선행: M4-06의 분류 · 상품 조회.
> 끝나면: `https://sub.gijun.net`을 열면 콘솔이 나온다. 분류 · 상품은 운영 `catalog`에서 읽고, 나머지(전시 · 장바구니 · 주문 · 결제 · 배송 · 관리자)는 더미가 답한다. 상품 그림과 배너는 이미지 저장소에서 나온다.

## 단계

- [x] 1. ADR-0009(콘솔이 공개 주소의 진입점, gateway는 그 뒤), ADR-0013(`/images/`를 콘솔의 nginx가 넘긴다), `deploy/README.md`, `CLAUDE.md` (Claude)
- [x] 2. `core` · `web`: 백엔드 모드 `mixed`(`MixedCommerceApi`), 페이지의 기본 모드(`index.html`의 `commerce-backend`) (Claude)
- [x] 3. `client/Dockerfile` · `client/web/nginx.conf`: 번들 + nginx, `/api/**` → gateway, `/images/**` → 이미지 저장소 (Claude)
- [x] 4. `deploy`: compose의 `console`(호스트 `127.0.0.1:19601`), gateway의 호스트 포트 제거, `deploy.sh`의 대상 `console`, `deploy-test.sh`, 호스트 nginx 사본 (Claude)
- [x] 5. 홈서버: 공용 인프라에 `infra-garage`, 버킷 · 키 · 시드 그림, `catalog` 스키마 V6, 시드 상품(SQL), 백엔드 · 콘솔 배포 (Claude)
- [ ] 6. 호스트 nginx의 `client_max_body_size 3M` 적용 (root, 사용자. 올리기 API가 생길 때까지는 없어도 된다)
- [ ] 7. homeserver-infra 저장소에 서버의 `~/infra` 변경(Garage)을 사본으로 반영 (사용자)

## 확인 기준

- `client/`에서 `./gradlew clean allTests :web:jsBrowserDistribution`이 통과한다.
- `bash deploy/deploy-test.sh`가 통과한다.
- 콘솔 이미지를 로컬에서 빌드해 띄우면 화면 주소 · 정적 파일 · `/api/**` · `/images/**`가 제 곳으로 간다.
- 공개 주소에서 메인 · 전체 상품 · 상품 상세 · 그림이 나오고 콘솔 오류가 없다.

## 규칙과 테스트

| 규칙 | 코드 | 테스트 |
|---|---|---|
| 모드는 주소의 `?backend=` → 저장된 값 → 페이지의 기본값 순으로 정한다. 기본값은 저장하지 않는다 | `core` `BackendMode.resolve` | `GatewayTest.backendModeTakesThePageDefaultUntilTheQueryChoosesOne` · `backendModeDefaultsToDemoAndRemembersTheQuery` |
| `mixed`는 분류 · 상품 목록 · 상품 상세만 gateway에서 읽고 나머지는 다른 구현에 맡긴다 | `core` `MixedCommerceApi` | `GatewayTest.mixedReadsCatalogFromGatewayAndLeavesTheRestToTheOther` |
| `client/**`가 바뀌면 `console`만 빌드한다 (`*.md` 제외). 콘솔의 gradle 파일은 백엔드를 빌드하지 않는다 | `deploy.sh` `classify` | `deploy-test.sh` "콘솔 소스" · "콘솔의 gradle · Dockerfile …" · "콘솔 문서만" · "콘솔 + 서비스" |
| 콘솔은 `git archive HEAD:client`로 빌드해 VERSION · latest로 push하고 pull해 띄운다. jar 빌드 · 플랫폼 기동이 없다 | `deploy.sh` `build_and_push` | `deploy-test.sh` "콘솔" · "콘솔만 고르기" · "콘솔 롤백" |
| `all`은 백엔드 10개와 콘솔이다. `--tag`의 `all`은 백엔드 10개다 | `deploy.sh` | `deploy-test.sh` "all" · "롤백 all" |

## 기록

- **공개 주소의 진입점을 gateway에서 콘솔로 바꿨다.** 호스트 포트 `127.0.0.1:19601`은 그대로 두고 받는 컨테이너만 바꿔, 호스트 nginx(root)를 고치지 않고 배포로 끝난다. 호스트 nginx는 통째로 넘기기만 하고 경로는 콘솔의 nginx가 가른다.
- **콘솔의 nginx는 넘길 곳의 이름을 요청 때 푼다** (`resolver 127.0.0.11` + 변수). gateway나 저장소가 없거나 다시 떠도 콘솔은 뜨고, 그동안 `/api/**`는 502 · 504, `/images/**`는 404다.
- **`mixed`에서 상품 ID는 운영과 더미가 같아야 담긴다.** 둘 다 `infra/seed/catalog.json`에서 같은 순서로 만들어 `P0001`~가 맞는다. 운영에만 있는 상품을 담으면 더미가 `PRODUCT_NOT_FOUND`로 답한다. 관리자 화면(더미)에서 등록한 상품은 구매자 목록(운영)에 나오지 않는다.
- **운영의 상품은 SQL로 넣었다** (`infra/seed/dev/catalog.sql`). 등록 · 공개 API가 없어 `seed.sh`를 못 돌린다. 이벤트가 나가지 않아 `inventory` · `cart` · `order`에 사본이 없다. 명령 쪽이 생기면 이 행을 지우고 `seed.sh`로 다시 넣는다 ([infra/seed/dev/README.md](../../../infra/seed/dev/README.md)).
- **롤백의 `all`에 콘솔을 넣지 않았다.** 콘솔 이미지가 없는 옛 VERSION으로 돌아갈 때 pull이 깨지지 않게 하려는 것이다. 콘솔은 `--tag <VERSION> console`로 따로 돌린다.
- **`deploy.sh`의 알림을 줄였다.** 시드 그림은 파일마다가 아니라 한 번만 알리고, `infra/seed/**`(데이터 · 스크립트)는 대상이 없는 파일로 본다.
- 확인 (2026-12-08): `client` `allTests :web:jsBrowserDistribution` 통과(테스트 373건), `deploy-test.sh` 202건 통과. 콘솔 이미지를 로컬에서 빌드해 dev Garage와 가짜 gateway에 붙여 화면 주소 · 정적 파일 200, `/api/**`가 gateway로(헤더 `Host` · `X-Forwarded-Proto` 그대로), `/images/**` 200 · 없는 그림 404 · 쓰기 404, gateway가 없을 때 `/api/**` 504 · 화면 200을 봤다.
- 홈서버 적용 (2026-12-08, VERSION 0.1.44, 커밋 `70d226b`):
  - 공용 인프라 `~/infra`에 `infra-garage`를 더해 그것만 띄웠다. `init.sh`로 버킷 · 키 · 웹 공개, `images.sh`로 그림 94장.
  - `commerce_catalog`를 덤프로 백업하고(`~/deploy-src/db-backups/`) V3~V6을 적용한 뒤 `catalog.sql`로 분류 33 · 상품 92(공개 91)를 넣었다. 그 전에는 상품이 0건이었다.
  - `deploy.sh changed`로 백엔드 10개와 콘솔을 0.1.15 → 0.1.44로 올렸다. gateway의 호스트 포트가 빠지고 콘솔이 `127.0.0.1:19601`을 받았다.
  - 공개 주소: `/` · `/products` 200, `/api/categories` · `/api/products` 200, `/images/products/*` · `/images/banners/*` 200, 없는 그림 404, `/actuator/health` 404, `/version.txt` `0.1.44`.
  - 헤드리스 Chrome으로 공개 주소를 열어 7건 통과, 콘솔 오류 0건: 배너 그림이 저장소에서 오고, 전체 상품이 gateway의 `/api/products`를 부르고 그림 20/20이 나오고, 운영 상품 `P0092`가 더미 장바구니에 담긴다.
- 그 뒤 바뀐 것: `mixed`에서 이벤트 · 기획전의 공개 조회도 gateway로 가고 `display-service`의 DB에서 나온다 ([M5-10](../M5/10-verify.md)). 운영의 상품은 Takt 라인업 144개(공개 143)로 바뀌었고 여전히 SQL로 넣은 것이다 ([M4-12](12-takt-lineup.md), [M1 "알려진 남은 일"](../M1-core-loop.md)). 위의 분류 33 · 상품 92 · 그림 94장은 옛 가게의 것이다.

## 화면 (운영, `https://sub.gijun.net`)

| 화면 | 파일 |
|---|---|
| 메인 (1440px) | [prod-main-desktop.png](07-deploy/prod-main-desktop.png) |
| 전체 상품 — 운영 `catalog`의 상품과 저장소의 그림 (1440px) | [prod-products-desktop.png](07-deploy/prod-products-desktop.png) |
| 운영 상품을 담은 장바구니 (1440px) | [prod-cart-desktop.png](07-deploy/prod-cart-desktop.png) |
| 메인 (390px) | [prod-main-mobile.png](07-deploy/prod-main-mobile.png) |
