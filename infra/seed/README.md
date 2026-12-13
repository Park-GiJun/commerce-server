# infra/seed

가게의 처음 데이터다. 컨셉은 **게이밍 주변기기 브랜드 Takt**(탁트)의 직영 가게다. 파는 것은 전부 Takt의 제품이고 PC 부품은 팔지 않는다. 대분류 3 · 중분류 11 · 소분류 24 · 상품 144개.

| 파일 | 내용 |
|---|---|
| `catalog.json` | 분류 나무와 상품. **정본은 이 파일 하나다** |
| `seed.sh` | `catalog.json`을 gateway의 관리자 API로 넣는다 |
| `display.json` | 전시의 처음 내용: 기획전 일곱 · 배너 넷 · 띠 둘 |
| `display.sh` | `display.json`을 `display-service`의 관리자 API로 넣는다 (임시 길, 아래 "display.sh") |
| `images.sh` | 시드 상품 그림 · 메인 배너를 상품 이미지 저장소의 버킷 `commerce-images`에 올린다 ([infra/storage/README.md](../storage/README.md), ADR-0013) |
| `dev/` | 명령 쪽 백엔드가 생기기 전까지 쓰는 임시 길(로컬 dev · 홈서버). 같은 데이터를 `commerce_catalog`에 SQL로 바로 넣는다 (`./dev seed`). 조회를 눈으로 보기 위한 것이고 이벤트를 내지 않는다 ([dev/README.md](dev/README.md)) |

콘솔의 더미 백엔드도 같은 데이터를 쓴다. `client/demo`의 `SeedCatalog.kt`는 이 파일에서 만든 것이고, 둘이 어긋나면 `client`의 `SeedCatalogFileTest`가 실패한다. `catalog.json`을 고치면 `client/`에서 `./gradlew :demo:generateSeed`로 다시 만든다 (`client/README.md`).

## catalog.json

```
categories[]            대분류
  name
  children[]            중분류
    name
    children[]          소분류
      name
      products[]
        slug            영문 소문자 · 숫자 · 하이픈. 이 파일 안에서 상품을 가리키는 이름이다. 그림 파일 이름과 입고의 멱등 키에 쓴다
        name            상품 이름 1~100자. 겹치지 않는다 (seed.sh가 이름으로 이미 있는 상품을 찾는다)
        description     상품 설명 0~1,000자
        price           원. 0보다 큰 정수
        stock           공개 뒤 입고할 수량. 0이면 입고하지 않는다 (품절로 보인다)
        published       false이면 등록만 하고 공개하지 않는다 (DRAFT)
        imageUrl        /images/products/<slug>.webp 또는 null
```

- 규칙은 F001 §2 · §3이다: 분류 이름 1~30자, 상품 이름 1~100자, 설명 0~1,000자, 가격 `> 0`, `imageUrl`은 `ImageUrl`의 경로 꼴. `seed.sh`가 보내기 전에 확인하고 `client`의 `SeedCatalogTest`도 같은 것을 본다.
- `imageUrl`은 공개 주소의 경로다. 그림 파일의 정본은 `client/web/src/jsMain/resources/images/products/<slug>.webp`이고, 로컬 · 더미에서는 콘솔이 그 파일을 내고 운영에서는 `images.sh`가 저장소에 올린 사본(`products/<slug>.webp`)을 nginx가 낸다 (ADR-0013).
- 실제 브랜드 · 모델명을 쓰지 않는다. 가게의 자체 브랜드 Takt와 그 라인 이름만 쓴다 (아래 "Takt 라인업"). USB-C · 블루투스 · PBT · PTFE처럼 규격 · 소재를 가리키는 말은 쓴다.
- 가격대는 9,900원~329,000원이고 무료 배송 기준 50,000원의 양쪽에 걸친다. 품절(`stock` 0) 하나(`rondo-pro`), 공개 전 하나(`blende-key-light`), 그림을 두지 않는 상품 하나(`coda-grip-tape`)가 섞여 있다.
- 최신순 첫 화면(20개)은 서로 다른 소분류의 상품이어야 한다 (`SeedCatalogTest`). 그래서 소분류는 20개 이상이고, 상품은 **바퀴 단위로 앞 소분류부터 차례로** 더한다: 모든 소분류가 n개가 된 뒤에 n+1번째를 파일의 앞 소분류부터 채운다. 한 바퀴를 건너뛰어 한 소분류에만 몰아 더하면 첫 화면에 같은 소분류가 겹친다.
- 넣는 순서: 분류는 파일 순서(대 → 중 → 소), 상품은 **소분류마다 첫 상품부터 한 바퀴씩** 돈다. 최신순 첫 화면에 한 분류만 몰리지 않게 하려는 것이다. 더미 백엔드도 같은 순서로 넣는다.

## Takt 라인업

Takt는 이 가게의 가상 브랜드다. 한 브랜드가 제품군마다 라인을 두고, 라인 안에서 등급과 변형으로 모델이 갈린다. 라인 이름은 브랜드 이름(Takt: 박자 · 주기)을 따라 음악 · 박자의 말(독일어 표기)에서 골랐다.

| 제품군 | 라인 | 읽기 | 성격 | 가격대 |
|---|---|---|---|---|
| 키보드 | Kadenz | 카덴츠 | 주력 기계식. 배열(풀배열 · TKL · 75% · 65% · Mini 60%)과 스위치로 갈린다. Pro는 자석축 · 무선. Pad는 같은 스위치의 매크로 · 숫자 · 왼손 · 다이얼 패드 | 49,000~259,000원 |
| 키보드 | Tenuto | 테누토 | 로우프로파일 무선 (TKL · 75% · 풀배열). Pro는 자석축 | 169,000~249,000원 |
| 키보드 | Metro | 메트로 | 보급 멤브레인 (풀배열 · TKL) | 35,000원~ |
| 마우스 | Akzent | 악첸트 | 초경량 대칭형. Pro는 대회용(8K), Mini는 작은 손용 | 109,000~189,000원 |
| 마우스 | Synkope | 싱코페 | 오른손 인체공학. Pro는 경량 · 4K, Mini는 작은 손용, 버티컬 | 69,000~179,000원 |
| 마우스 | Auftakt | 아우프탁트 | 보급 (유선 · 무선) | 29,000원~ |
| 마우스패드 | Fermate | 페르마테 | 천(M · L · XXL) · 하드 · 알루미늄 · 글라스 | 19,000~105,000원 |
| 컨트롤러 | Rondo | 론도 | 게임패드. Pro는 뒷면 패들 · 충전 거치대, 모바일은 폰을 끼운다 | 45,000~179,000원 |
| 헤드셋 | Resonanz | 레조난츠 | 주력 무선. Pro는 ANC, 오픈형 | 189,000~329,000원 |
| 헤드셋 | Oktave | 옥타베 | 보급 유선(3.5mm · USB) | 59,000~79,000원 |
| 이어폰 | Motiv | 모티프 | 저지연 무선 이어폰 · 유선(USB-C · 3.5mm). Pro는 듀얼 드라이버 | 29,000~199,000원 |
| 스피커 | Akkord | 아코르트 | 2.0 · 2.1 스피커(Mini · 2.0 · 2.1) · 사운드바(Bar Mini · Bar · Bar Pro) | 59,000~249,000원 |
| 마이크 | Arie | 아리에 | USB 마이크(Mini · 기본 · Pro)와 붐 암 · 데스크 스탠드 · 팝 필터 · 쇼크 마운트 | 15,000~219,000원 |
| 웹캠 · 조명 | Blende | 블렌데 | 웹캠(Mini · FHD · Pro 4K)과 링 라이트 · 키 라이트(기본 · Mini) · 모니터 라이트 바 · 라이트 스트립 | 35,000~219,000원 |
| 액세서리 | Coda | 코다 | 키캡 · 스위치 · 손목 받침 · 번지 · 그립 · 피트 · 충전 독 · 스탠드 · 행어 · 케이블 | 9,900~69,000원 |

- **이름은 `Takt <라인> [등급] [변형]`이다.** 등급은 없으면 기본이고 `Pro`가 고급이다. 보급은 등급이 아니라 따로 둔 라인이다(Metro · Auftakt · Oktave). 변형은 배열 · 크기(`TKL` · `75%` · `Mini 60%` · `M` · `XXL`), 연결(`무선` · `유선` · `USB`), 스위치(`리니어` · `택타일`), 색(`화이트` · `그레이`) 순으로 붙인다. 예: `Takt Kadenz Pro 75% 무선`.
- **slug는 `<라인>-<변형>`이다** (`kadenz-tkl-linear`, `akzent-pro-8k`). 라인 이름을 소문자로 앞에 둔다.
- 라인 하나는 제품군 하나에만 쓴다. 예외는 같은 부품을 나눠 쓰는 것뿐이다(`Kadenz Pad`는 Kadenz의 스위치를 쓴 매크로 패드 · 숫자 패드다).
- 구성은 게이밍 주변기기 브랜드의 흔한 방식(제품군마다 라인, 라인 안의 등급 · 변형)을 따랐다. **실제 브랜드의 라인 이름 · 상표 · 로고 · 제품 디자인은 가져오지 않는다.** 새 라인 이름을 지을 때는 실제 주변기기 상표와 겹치지 않는지 먼저 본다.
- 상품 그림에는 글자와 로고를 넣지 않는다. 그림 프롬프트에도 실제 브랜드 이름을 넣지 않는다.
- **이미 있는 상품의 순서 · 이름 · slug는 바꾸지 않는다.** 운영 DB에 dev 시드의 번호(`P0001`~)로 들어가 있어, 바뀌면 `dev/catalog.sql`이 "같은 번호가 다른 이름으로 있다"로 멈춘다. 새 상품은 바퀴의 뒤에만 더한다.
- **상품을 더하는 PR마다 더미 저장본의 버전(`client/demo`의 `DemoState.VERSION`)을 하나 올린다.** 올리지 않으면 그사이 콘솔을 연 브라우저가 상품 수가 적은 옛 저장본을 계속 쓴다.
- 상품은 묶음으로 계속 더한다. 더할 때는 이 표의 라인 안에서 변형을 늘리는 것이 먼저고, 새 라인은 표에 먼저 적는다. 더한 묶음의 기록은 [M4-12](../../docs/plan/M4/12-takt-lineup.md)에 있다.

## seed.sh

DB에 직접 넣지 않는다. 상품 공개가 `catalog.product.published.v1`을 내야 `inventory` · `cart` · `order`의 사본이 생긴다 (F001 §8.1 · §9-3).

```
SEED_BASE_URL=<gateway 주소> SEED_ADMIN_EMAIL=<관리자 이메일> SEED_ADMIN_PASSWORD=<비밀번호> bash infra/seed/seed.sh
bash infra/seed/seed.sh --dry-run        # 서버에 보내지 않고 보낼 요청을 순서대로 적는다
```

| env | 뜻 | 기본값 |
|---|---|---|
| `SEED_BASE_URL` | gateway 주소 | 없다 (없으면 실패) |
| `SEED_ADMIN_EMAIL` | `ADMIN` 역할로 가입해 둔 회원의 이메일 (F001 §5.1) | 없다 |
| `SEED_ADMIN_PASSWORD` | 그 회원의 비밀번호 | 없다 |
| `SEED_FILE` | 넣을 데이터 | `infra/seed/catalog.json` |
| `SEED_STOCK_WAIT` | 공개 뒤 재고 행이 생기기를 기다리는 횟수 (1초 간격) | 30 |

- 필요한 것: bash 4 이상, `curl`, `jq`.
- 순서: 로그인 → 분류 조회 · 생성 → 관리자의 상품 목록을 끝 페이지까지 읽기 → 상품 등록 · 공개 → 입고.
- **다시 돌려도 안전하다.** 분류는 같은 상위 분류 아래의 이름으로, 상품은 이름으로 찾아 있으면 만들지 않는다. 공개한 상품은 다시 공개하지 않는다. 입고의 `Idempotency-Key`는 `seed-<slug>`라 같은 수량은 다시 더해지지 않는다 (F001 §6 멱등).
- `stock`을 바꾼 뒤 다시 돌리면 그 상품의 입고가 422 `IDEMPOTENCY_KEY_REUSED`다. 스크립트는 "어긋남"으로 세고 나머지를 끝낸 뒤 1로 끝난다. 수량을 맞추는 것은 관리자 화면의 입고로 한다.
- 입고는 공개 직후에는 404일 수 있다. 재고 행은 `inventory`가 공개 이벤트를 받아야 생긴다. 스크립트는 `SEED_STOCK_WAIT`번까지 기다렸다 다시 보낸다.
- 비활성 분류가 `catalog.json`의 분류와 이름이 같으면 멈춘다. 비활성 분류에는 상품을 넣지 못하고 되살리는 API가 없다 (F001 §2).
- 요청 · 응답 본문의 필드 이름은 F001 §6의 요지와 콘솔 `core`의 화면 모델을 따랐다: `email` · `password` → `accessToken`, `name` · `parentId` → `categoryId`, 분류 나무의 `categoryId` · `name` · `status` · `children`, `categoryId` · `name` · `description` · `price` · `imageUrl` → `productId`, 상품 목록의 `items[]`(`productId` · `name` · `status`) · `nextCursor`, 입고의 `quantity`. 백엔드가 응답 본문을 정하면(M4 단계 06 전) 여기를 맞춘다.

## display.json

```
exhibitions[]
  title           기획전 제목 1~60자. 겹치지 않는다 (display.sh가 제목으로 이미 있는 기획전을 찾는다)
  description     설명 0~500자
  startsInDays    넣는 순간부터 며칠 뒤에 시작하는가. 음수면 이미 시작한 것이다
  lastsDays       며칠 동안인가
  displayOrder    노출 순서. 작은 것이 앞이다
  published       false이면 만들기만 하고 공개하지 않는다 (DRAFT)
  banner          배너 그림 이름 또는 null. 있으면 같은 제목 · 기간 · 순서의 배너를 만들어 공개하고 이 기획전으로 잇는다
                  그림은 /images/banners/<이름>.webp 다 (images.sh가 올린다)
  products[]      상품의 slug 1~20개. catalog.json의 공개 상품이어야 한다. 이 순서로 보인다
strips[]
  title           띠 제목 1~60자. 겹치지 않는다
  startsInDays · lastsDays
  linkTo          눌렀을 때 갈 기획전의 제목 또는 null
  ended           true이면 공개한 뒤 바로 끝낸다 (끝난 행사가 관리자 목록에 보이게 하려는 것)
```

- 규칙은 F002 §2 · §5다. `display.sh`가 보내기 전에 확인한다.
- 기간은 날짜가 아니라 **넣는 순간부터의 날수**다. 노출 중인 것(기획전 넷과 그 배너, 띠 하나)은 끝이 넣는 순간부터 1년 뒤다(`startsInDays` -1 · `lastsDays` 366). 고치는 API가 없어(F002 §2) 짧게 잡으면 메인이 금방 빈다. 시작 전인 것 둘 · 초안 하나 · 끝낸 띠 하나는 더미와 같은 길이다.
- 콘솔의 더미 백엔드도 같은 내용이다. `client/demo`의 `DemoDisplaySeed.kt`와 이 파일이 **기간의 길이(`lastsDays`)를 빼고** 어긋나면 `client`의 `DisplaySeedFileTest`가 실패한다. 더미는 브라우저마다 새로 심어 기간이 짧아도 되고(7 · 14 · 30일), 이 파일은 한 번 넣고 오래 보여야 해서 길이만 다르다. 한쪽을 고치면 다른 쪽을 함께 고친다. 더미의 판매 시드(`SALES`)는 이 파일에 없다. 판매 집계 · 순위가 백엔드에 생기면(M5-07~09) 주문으로 쌓인다.

## display.sh

DB에 직접 넣지 않고 `display-service`의 관리자 API를 부른다. 검증(기간 · 제목 · 상품이 사본에 있는가)과 감사 컬럼이 API를 거쳐야 맞게 들어간다.

```
SEED_BASE_URL=<display-service 주소> SEED_CATALOG_URL=<catalog-service 또는 gateway 주소> SEED_ACTOR_ID=<관리자 회원 ID> bash infra/seed/display.sh
bash infra/seed/display.sh --dry-run     # 서버에 보내지 않고 보낼 요청을 순서대로 적는다
```

| env | 뜻 | 기본값 |
|---|---|---|
| `SEED_BASE_URL` | `display-service` 주소 | 없다 (없으면 실패) |
| `SEED_CATALOG_URL` | 공개 상품 목록(`GET /api/products`)을 읽을 주소. `catalog-service` 또는 gateway | 없다 |
| `SEED_ACTOR_ID` | 감사 컬럼(`created_by` · `updated_by`)에 남을 관리자 회원 ID | 없다 |
| `SEED_DISPLAY_FILE` | 넣을 데이터 | `infra/seed/display.json` |
| `SEED_FILE` | slug를 상품 이름으로 바꿀 때 읽는 상품 시드 | `infra/seed/catalog.json` |

- **임시 길이다.** `seed.sh`는 gateway에 로그인해 토큰으로 관리자 API를 부르지만, 로그인(`user-service`)이 아직 없어 이 스크립트는 **gateway를 거치지 않고 `display-service`에 직접** 보내고 행위자를 `X-User-Id` 헤더로 싣는다. gateway가 하는 일(JWT 검증 · `SCOPE_ADMIN` 확인 · `X-User-Id` 주입, ADR-0004)을 건너뛰는 것이므로 서비스 포트에 닿을 수 있는 곳(로컬, 홈서버의 compose 네트워크 안)에서만 돌린다. 서비스 포트를 바깥에 열지 않는다. **로그인이 생기면 `seed.sh`처럼 `SEED_BASE_URL`을 gateway로 바꾸고 `SEED_ADMIN_EMAIL` · `SEED_ADMIN_PASSWORD`로 받은 토큰을 싣게 고치고, `SEED_ACTOR_ID`와 `X-User-Id`를 없앤다** ([M5-00 결정 8](../../docs/plan/M5/00-decisions.md)).
- 주소 · 회원 ID에는 기본값이 없다. 스크립트와 이 문서에 호스트 주소 · 계정을 적지 않는다.
- 필요한 것: bash 4 이상, `curl`, `jq`(1.5 이상), 그리고 `date` · `mktemp` · `head` · `sed` · `tr`(coreutils나 busybox의 것이면 된다). 스크립트 옆에 `display.json`과 `catalog.json`이 있어야 한다.
- 순서: 공개 상품 읽기(이름 → `productId`) → 이미 있는 기획전 · 행사 읽기 → 기획전(만들기 · 공개) → 그 기획전의 배너 → 띠.
- **먼저 있어야 하는 것**: 상품 시드가 들어가 있고(`seed.sh` 또는 `dev/`), `display`의 상품 사본 채우기가 끝나 있어야 한다(`product_copy_backfill.completed_at`, F002 §5.5). 사본에 없는 상품이 든 기획전은 422 `PRODUCT_NOT_DISPLAYABLE`이고 스크립트는 거기서 멈춘다. 배너 그림은 `images.sh`가 올린다.
- **홈서버에서 돌리기.** 서비스 포트는 호스트에 열려 있지 않으므로 compose의 내부 망 `commerce-net`에 붙은 임시 컨테이너에서 돌린다. checkout(`~/deploy-src/commerce-server`)에서:

  ```
  docker run --rm --network commerce-net -v "$PWD/infra/seed:/seed:ro" \
      -e SEED_BASE_URL=http://commerce-display-service:19624 \
      -e SEED_CATALOG_URL=http://commerce-catalog-service:19612 \
      -e SEED_ACTOR_ID=<관리자 회원 ID> \
      alpine:3 sh -c 'apk add --no-cache bash curl jq >/dev/null && bash /seed/display.sh'
  ```

  먼저 끝에 ` --dry-run`을 붙여 보낼 요청을 본다. 컨테이너 이름과 포트는 `deploy/docker-compose.yml`과 `config-repo`의 값이다. `<관리자 회원 ID>`는 `UserId`(UUID)이고 감사 컬럼에 그대로 남는다. 로그인이 없는 동안은 회원이 실제로 있는지 확인하지 않는다.
- **다시 돌려도 안전하다.** 기획전은 제목으로, 행사는 자리(`BANNER` · `STRIP`)와 제목으로 찾아 있으면 만들지 않는다. 공개 · 종료는 상태가 그 앞 단계일 때만 보낸다. 이미 있는 것의 기간 · 상품 · 순서는 고치지 않는다(고치는 API가 없다, F002 §2).
- 중간에 멈췄다 다시 돌리면 만든 데까지는 건너뛰고 이어서 한다. 기간의 기준 시각은 돌릴 때마다 다시 잡으므로 뒤에 만든 것의 기간이 그만큼 늦다.
