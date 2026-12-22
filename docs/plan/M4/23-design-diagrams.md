# M4-23. 설계 그림 모음: 문서를 그린 그림과 콘솔 상단의 「설계」

> 근거: [F001](../../design/F001-core-commerce-loop.md) · [F002](../../design/F002-display-main.md) · [ADR-0005](../../adr/0005-outbox-relay.md) · [ADR-0009](../../adr/0009-homeserver-deploy-registry-images.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md) · [ADR-0017](../../adr/0017-build-on-homeserver-without-registry.md), [docs/diagrams/README.md](../../diagrams/README.md). 선행: M4-07.
> 끝나면: 설계 문서를 그린 그림이 한곳에 모여 있고, 콘솔 상단에서 한 번에 가고, 원본을 고쳐 명령 하나로 다시 만들 수 있다.

## 단계

- [x] 1. 그림 22장 (Claude)
- [x] 2. 원본 · 스크립트 · 목록 페이지 · 더하는 법 (Claude)
- [x] 3. 콘솔 상단의 「설계」와 nginx 의 `/design/` (Claude)
- [x] 4. 확인 (Claude)

## 한 것

### 1. 그림

[Archify](https://github.com/tt-a1i/archify) 3.4.0으로 만들었다. Archify 는 저장소에 넣지 않았다. 그림마다 요소 · 선에 근거(파일과 줄 번호, 기준 커밋 `0b71d32`)를 달았고, `finalize`(스키마 · 배치 · 글자 예산 · 근거 줄 · 헤드리스 브라우저 검사)를 `showcase` 품질로 모두 통과했다.

| 묶음 | 그림 (`<slug>`) | 종류 | 근거 |
|---|---|---|---|
| 전체 구성 | `system` 전체 구성 | architecture | F001 §4 · §7, `api-gateway.yml`, 콘솔 · 호스트 nginx |
| | `service-internals` 서비스 내부 구조 | tree | `CLAUDE.md` "서비스 내부 구조" |
| 흐름 | `product-publish` 상품 공개 · 입고 | sequence | F001 §8.1 |
| | `order-flow` 주문 → 재고 예약 → 결제 → 배송 | sequence | F001 §8.2 |
| | `cancel-expire` 취소 · 만료 | sequence | F001 §8.3 |
| 상태 전이 | `order-lifecycle` · `reservation-lifecycle` · `payable-order-lifecycle` · `shipment-lifecycle` | lifecycle | F001 §5.3 · §5.5 ~ §5.7 |
| | `display-status` 행사 · 기획전 | lifecycle | F002 §5.2 |
| 이벤트 | `event-topics` 토픽 열하나의 발행 · 소비 | architecture | F001 §7 |
| | `outbox-relay` outbox 와 멱등 소비 | sequence | ADR-0005, `CLAUDE.md` "Kafka 규칙" |
| 데이터 | `erd-catalog` · `erd-inventory` · `erd-display` · `erd-user-cart` | erd | `infra/db/<svc>/V*.sql`, F001 §5 · F002 §5.1 |
| | `erd-order` · `erd-payment-shipping` | erd | F001 §5.5 ~ §5.7 (설계) |
| 전시 | `display-overview` 전시 구성 | architecture | F002 §5 ~ §8 |
| 운영 | `deploy-network` 배포 · 망 | architecture | `deploy/docker-compose.yml` · `deploy.sh` · `Jenkinsfile`, ADR-0009 · 0017 |
| | `read-write-split` 읽기 · 쓰기 분리 | architecture | ADR-0010 |
| | `observability` 관측 | architecture | ADR-0009, `config-repo/application.yml` |

전체 구성도에서 서비스 · Kafka · gateway 를 누르면 그 아래 그림으로 내려간다.

**전체 구성도에 반영한 재확인 결과**: `order`가 재고 · 결제 · 배송의 결과 이벤트를 모두 받는다(소비 7), `product.published`의 소비자는 `inventory` · `cart` · `order` · `display` 넷, `order.confirmed`는 `payment` · `cart`, `order.paid`는 `inventory` · `shipping` · `display`, `order.cancelled`는 `inventory` · `payment`. gateway 의 라우트는 여덟 서비스 전부. 서비스 사이의 HTTP 조회는 `order → cart` · `display → catalog` 둘. 전체 구성도는 서비스마다 "발행 n · 소비 n"만 적고, 토픽별 선은 `event-topics`에 있다.

**설계와 구현이 다른 곳**은 그림마다 "설계와 구현" 카드로 적었다. 지금 코드에 있는 Kafka 리스너는 `inventory` · `display`의 `product.published` 둘이고, `cart` · `order` · `payment` · `shipping`은 골격이다. 마이그레이션이 없는 표(order · payment · shipping · cart)의 ERD 는 F001 §5 의 컬럼만 타입 없이 적고 관계를 점선으로 그렸다. `display-overview`는 구현된 길을 실선, F002 의 설계뿐인 길(판매 집계 · 순위 · 맞춤상품)을 점선으로 그렸다.

**그리지 않은 것과 이유**

- 전체 구성도의 DB 선: 서비스 여덟에서 한 곳으로 가는 선이 Kafka 선과 겹쳐 읽히지 않는다. 카드에 적고 `read-write-split` · `deploy-network`에 그렸다.
- 판매 집계(F002 §8.2) · 사본 채우기(§8.5)의 따로 된 흐름 그림: `display-overview`의 선과 설명으로 줄였다. 판매 집계는 구현(M5-07) 뒤에 sequence 로 더하는 것이 맞다.
- 관측의 Alloy 뒤(저장 · 대시보드)와 로그를 모으는 길: 이 저장소에 근거가 없다. `observability`는 컨테이너 stdout 까지만 그렸다.
- 토픽 흐름을 `dataflow`로: 한 단계에 다섯 줄까지라 토픽 열하나가 들어가지 않는다. `architecture`의 손 배치로 그렸다.
- `category`의 자기 참조: ERD 가 자기 자신으로 가는 관계를 그리지 못해 카드에 적었다.

### 2. 다시 만드는 길

- 원본은 `docs/diagrams/src/<묶음>/<slug>.<종류>.json`, 묶음은 `groups.json`, 목록의 스타일은 `index.css`다.
- `node docs/diagrams/build.mjs --archify <경로>`(또는 `ARCHIFY_CLI`)가 전부 다시 만든다. 결과물은 `client/web/src/jsMain/resources/design/`이다. 하나라도 검사에 떨어지면 멈추고 목록은 고치지 않는다.
- 목록 페이지 `/design/`는 콘솔의 디자인 토큰(`--ds-*`)과 글꼴을 쓰고, 묶음 · 종류 · 제목 · 근거 문서를 보여 준다. 콘솔로 돌아가는 링크가 있다.
- 더하는 법과 자주 걸리는 검사는 `docs/diagrams/README.md`에 적었다.

**크기**: Archify 의 HTML 은 장마다 뷰어를 통째로 담아 1.24MB 다 (스크립트 654KB · 스타일 310KB · 글꼴 130KB). 22장이면 27MB 다. 스크립트와 스타일은 모든 그림이 같아, 빌드가 내용 해시를 붙인 파일 한 벌(`_shared/viewer-<해시>.js` · `.css`)로 빼고 그림은 그것을 가리키게 했다. 장당 234~317KiB, 폴더 전체 6.7MB 가 됐다. nginx 가 gzip 으로 보내 받는 크기는 그림 한 장 135~145KB, 뷰어 스크립트 180KB(처음 한 번)다. 글꼴 스타일은 내보내기가 id 로 읽어 가므로 그림 안에 남겼다. 같은 원본으로 두 번 만들면 결과가 바이트까지 같다(전체 빌드 두 번의 해시 비교).

### 3. 콘솔

- 상단 바의 주 메뉴 끝에 「설계」(아이콘 `workflow`)를 더했다. 화면 주소가 아니라 정적 파일이라 `AppLink`가 아닌 보통 링크이고 `/design/index.html`로 간다. 메뉴 항목과 같은 클래스라 좁은 화면에서는 메뉴 단추 안으로 들어가고, 초점 · 어두운 화면의 모양도 메뉴와 같다. 문구는 `ShellText.DESIGN` · `DESIGN_TITLE`이다.
- 콘솔 nginx 에 `/design/`을 더했다. 파일 그대로 내보내고(`Cache-Control: no-cache`, `nosniff`), 없는 파일은 404 다. `/design`은 `/design/`로 넘긴다. 그 밖의 화면 주소는 그대로 `index.html`이다.
- 그림은 밖의 자원을 부르지 않는다. 콘솔에는 CSP 가 없어 부딪히는 것이 없다.
- 그림의 밝기는 그림의 설정이 없을 때 콘솔의 것(`commerce-theme`, 없으면 밝은 화면)을 물려받는다.

## 확인

| 무엇 | 결과 |
|---|---|
| `node docs/diagrams/build.mjs` (22장 `finalize`, showcase) | 전부 통과. 1분 37초 |
| `client`: `:web:checkStructure :web:jsBrowserDistribution :core:allTests` | 통과 |
| 배포 이미지의 `nginx.conf` + 배포 번들 (`nginx:stable-alpine` 임시 컨테이너) | `nginx -t` 통과. `/design` 301, `/design/` · `/design/index.html` · `/design/<그림>.html` · `index.css` · `_shared/*` 200(gzip), 없는 그림 404. `/` · `/products` · `/orders/abc` · `/admin/products`는 `index.html`, `/ds/tokens.css` 200 |
| 개발 서버 (`:web:jsBrowserDevelopmentRun`, 19630) | `/design/index.html` · `/design/` · 그림 · 공유 파일 200, `/products`는 콘솔 |
| 헤드리스 Chrome 으로 연 그림 여섯과 목록 | 콘솔 오류 없음. 처음 여는 그림은 밝은 화면 |
| 화면 캡처 | 메인 390 · 768 · 1280px(1280에서는 상단 바에, 그보다 좁으면 메뉴 단추 안에 「설계」), 목록 390 · 768 · 1280px, 그림 열한 장(1440~1500px) |

돌리지 않은 것: 서버 모듈의 테스트(서버 코드는 고치지 않았다), `client`의 `:demo` · `:contract` 테스트(고치지 않았다).

확인하지 못한 것:

- 뷰어의 내보내기(SVG · PNG)를 공유 파일로 뺀 뒤에 눌러 보지 못했다. 스타일을 `document.styleSheets`로 읽는 코드라 같은 출처의 링크로도 읽히지만 직접 본 것은 아니다.
- 그림 22장 가운데 눈으로 본 것은 열한 장이다. 나머지(취소 · 만료, 상품 공개, 상태 전이 넷, ERD 넷, outbox, 관측, 내부 구조)는 `finalize`의 겹침 검사만 통과했다.
- 390px 에서 순서도 같은 넓은 그림은 통째로 줄어 글자가 작다. 뷰어의 확대로 본다.
- 어두운 화면의 목록 페이지와 운영 주소(`sub.gijun.net/design/`)는 배포 뒤에 본다.

## 찾은 것 (고치지 않았다)

- `deploy/docker-compose.yml` 머리 주석의 "Spring 앱 9개"는 낡았다. `lab-otlp`에 붙는 것은 11개(플랫폼 셋 + 서비스 여덟)다. `observability` 그림의 카드에도 적었다.
