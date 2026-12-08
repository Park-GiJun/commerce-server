# infra/seed

가게의 처음 데이터다. 컨셉은 **컴퓨터 주변기기 · 부품 전문점**이다. 대분류 2 · 중분류 8 · 소분류 23 · 상품 92개.

| 파일 | 내용 |
|---|---|
| `catalog.json` | 분류 나무와 상품. **정본은 이 파일 하나다** |
| `seed.sh` | `catalog.json`을 gateway의 관리자 API로 넣는다 |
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
- 실제 브랜드 · 모델명을 쓰지 않는다. 이름은 사양으로 짓는다 (`27인치 QHD 165Hz 모니터`). HDMI · USB-C · 썬더볼트 · DDR5처럼 규격을 가리키는 말은 쓴다.
- 가격대는 4,900원~1,490,000원이고 무료 배송 기준 50,000원의 양쪽에 걸친다. 품절(`stock` 0) 셋, 공개 전 하나(`fan-hub`), 그림 없는 상품 하나(`dust-filter`)가 섞여 있다.
- 넣는 순서: 분류는 파일 순서(대 → 중 → 소), 상품은 **소분류마다 첫 상품부터 한 바퀴씩** 돈다. 최신순 첫 화면에 한 분류만 몰리지 않게 하려는 것이다. 더미 백엔드도 같은 순서로 넣는다.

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
