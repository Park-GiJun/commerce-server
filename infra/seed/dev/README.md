# infra/seed/dev

**명령 쪽 백엔드가 생기기 전까지 쓰는 임시 길이다.** 로컬 dev와, 같은 이유로 홈서버에서 쓴다. 조회 화면을 눈으로 보려고 `commerce_catalog`에 분류 38개 · 상품 106개를 SQL로 바로 넣는다.

같은 데이터를 넣는 길이 둘이다. `../seed.sh`는 gateway의 관리자 API로 넣어 이벤트가 나가고 재고까지 들어간다. 진짜 길이지만 명령 쪽 백엔드가 있어야 돈다. 이 폴더의 SQL은 그 전에 조회만 보려는 지름길이고 이벤트를 내지 않는다.

```bash
./dev up
./dev seed
```

| 파일 | 내용 |
|---|---|
| `catalog.sql` | 넣는 SQL. **생성물이다.** 직접 고치지 않는다 |
| `generate.mjs` | `../catalog.json`에서 `catalog.sql`을 만든다. `--check`는 둘이 맞는지만 본다 |

정본은 `infra/seed/catalog.json`이다. 고치면 `node infra/seed/dev/generate.mjs`로 다시 만든다.

## 알고 쓴다

- **이벤트를 내지 않는다.** `catalog`의 표에만 넣으므로 `commerce.catalog.product.published.v1`이 나가지 않는다. `inventory`의 재고 행도, `cart` · `order`의 상품 사본도 생기지 않는다. 이 데이터로는 담기 · 주문을 할 수 없다. F001 §9-3(한 값의 소유자)을 어기지는 않지만, 공개의 뒷일(§8.1)을 건너뛴 데이터다.
- **명령 쪽(분류 · 상품 등록 · 공개)이 생기면 관리자 API로 넣는 스크립트로 바꾼다.** 그때 이 폴더는 지운다.
- 마이그레이션(`infra/db/catalog/V*.sql`)에 넣지 않는다. 홈서버 배포(`deploy/deploy.sh`)는 이 파일을 부르지 않는다. 홈서버에는 사람이 한 번 넣는다: `docker exec -i infra-postgres psql -U <admin> -d commerce_catalog < infra/seed/dev/catalog.sql`.
- **홈서버에 넣은 행은 `seed.sh`로 바꿀 때 먼저 지운다.** 이벤트 없이 생긴 상품이라 `inventory` · `cart` · `order`에 사본이 없다. `seed.sh`는 이름으로 이미 있는 상품을 건너뛰므로, 지우지 않으면 사본이 끝내 생기지 않는다.
- `JSON`의 `stock`은 쓰지 않는다 (`inventory`의 값이다).

## 넣는 방식

- 분류 번호는 `catalog.json`에 적힌 순서(깊이 우선)대로다: `C0001`~`C0038`.
- 상품은 `seed.sh`와 같은 순서로 넣는다: 소분류마다 첫 상품부터 한 바퀴씩. 번호 `P0001`~`P0106`와 등록 · 공개 시각(1분 간격, 고정)이 그 순서를 따른다. 최신순 첫 화면이 한 분류로 차지 않는다.
- `published`가 `false`인 상품(1개)은 `DRAFT`로 들어가 조회에 나오지 않는다.
- 롤은 `commerce_app`이다. 다시 돌려도 안전하다 (`ON CONFLICT DO NOTHING`). 번호를 주는 시퀀스는 넣은 번호 뒤로 옮긴다.
- 같은 번호가 다른 이름으로 이미 있으면 아무것도 넣지 않고 멈춘다. 그때는 `./dev reset && ./dev seed`.
