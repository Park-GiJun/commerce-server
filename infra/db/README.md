# infra/db

서비스별 스키마 마이그레이션. **서비스는 스키마를 올리지 않는다.** 앱 바깥의 Flyway 컨테이너(`flyway/flyway`)가 `infra/db/migrate.sh`로 적용한다 ([ADR-0007](../../docs/adr/0007-flyway-container-outside-apps.md)). 서비스의 JDBC 드라이버는 업무 쿼리에만 쓰고, 마이그레이션 라이브러리(Flyway · Liquibase)는 서비스에 넣지 않는다.

로컬은 저장소 루트의 `./dev up`이 DB 생성 · 마이그레이션 · 토픽까지 한 번에 한다. 홈서버는 아래 "홈서버" 절이다 (배포는 [ADR-0009](../../docs/adr/0009-homeserver-deploy-registry-images.md)).

## 적용 순서 (공유 Postgres)

1. DB · 롤 생성 (admin superuser로 한 번):

   ```
   psql -h <host> -p 5432 -U "$DB_ADMIN_USER" -d <기존 database> \
        -v app_password="$DB_PASSWORD" -f infra/init-databases.sql
   ```

2. 마이그레이션 (여덟 database에 **`commerce_app`으로**, 아직 적용하지 않은 `V*.sql`만 번호 순으로):

   ```
   bash infra/db/migrate.sh --env-file <env 파일> --network <망> migrate            # 여덟 database 모두
   bash infra/db/migrate.sh --env-file <env 파일> --network <망> migrate order      # 하나만
   bash infra/db/migrate.sh --env-file <env 파일> --network <망> info               # 이력 · 대기 중
   ```

   주소와 자격증명은 앱과 같은 env(`DB_USERNAME` · `DB_PASSWORD` · `USER_DB` … `DISPLAY_DB`, `host:port/database`)에서 읽는다. `--network`는 그 host에 닿는 docker 망이다. admin으로 적용하면 표 소유자가 admin이 되어 앱이 `permission denied`로 실패하므로 `DB_USERNAME`은 `commerce_app`이어야 한다.

## 홈서버 (공유 `infra-postgres`)

홈서버의 Postgres는 컨테이너 `infra-postgres`이고, docker 망 `infra-net`에서 `infra-postgres:5432`다 (별칭 `postgres`는 없다). 다른 저장소(trading 등)의 database가 같은 인스턴스에 있다. **commerce가 아닌 database · 롤은 건드리지 않는다.** 앱 · 마이그레이션이 읽는 env는 `~/deploy-src/commerce.env`(저장소 밖, 권한 600)이고, 같은 파일을 Jenkins Secret file `commerce-server-env`로 올린다. 키는 `deploy/.env.example`, DB 주소는 `infra-postgres:5432/commerce_<svc>`다.

checkout은 `~/deploy-src/commerce-server`(git clone)다. 거기서 한다.

1. DB · 롤 생성 (한 번). superuser는 컨테이너 안의 `POSTGRES_USER`다 (비밀번호를 꺼낼 필요가 없다). 앱 롤 비밀번호는 env 파일의 `DB_PASSWORD`를 표준 입력의 `\set`으로 넘긴다 (명령줄 인자에 남지 않게). 비밀번호에 작은따옴표를 쓰지 않는다:

   ```
   cd ~/deploy-src/commerce-server
   set -a; . ~/deploy-src/commerce.env; set +a
   { printf "\\set app_password '%s'\n" "$DB_PASSWORD"; cat infra/init-databases.sql; } \
       | docker exec -i infra-postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres'
   ```

2. 마이그레이션 (`commerce_app`으로, Flyway 컨테이너가 `infra-net`에서 `infra-postgres:5432`에 붙는다):

   ```
   bash infra/db/migrate.sh --env-file ~/deploy-src/commerce.env --network infra-net migrate
   bash infra/db/migrate.sh --env-file ~/deploy-src/commerce.env --network infra-net info
   ```

3. 새 `V*.sql`이 머지되면 배포 전에 2를 다시 한다. 배포 스크립트는 마이그레이션을 적용하지 않고 알림만 남긴다.

## 규칙

- 한 database 안에서는 번호 순으로 적용한다. database 사이에는 순서가 없다. 번호를 건너뛴 늦은 파일은 받지 않는다 (`outOfOrder=false`).
- 파일 하나는 한 트랜잭션으로 적용된다 (Flyway 기본). 중간에 실패하면 그 파일은 아무것도 남지 않는다. 운영 데이터가 있는 database는 적용 전에 `pg_dump`를 먼저 받는다.
- 적용된 `V*.sql`은 고치지 않는다. 바꾸려면 `V{N+1}__*.sql`을 더한다. 고치면 Flyway가 checksum 불일치로 멈춘다 (`validate`).
- 파일 이름은 `V{N}__{설명}.sql`이다. 테스트의 `TestDatabase.migrated(<svc>)`도 이 이름을 번호 순으로 읽는다.
- 도메인 불변식은 DB 제약(PK · NOT NULL · CHECK · UNIQUE)으로 강제한다.
- `clean`은 쓰지 않는다 (Flyway 기본값으로 막혀 있다). 로컬을 지우려면 `./dev reset`.

| database | 서비스 | 마이그레이션 |
|---|---|---|
| `commerce_user` | user-service | `user/V*.sql` |
| `commerce_catalog` | catalog-service | `catalog/V*.sql` |
| `commerce_inventory` | inventory-service | `inventory/V*.sql` |
| `commerce_cart` | cart-service | `cart/V*.sql` |
| `commerce_order` | order-service | `order/V*.sql` |
| `commerce_payment` | payment-service | `payment/V*.sql` |
| `commerce_shipping` | shipping-service | `shipping/V*.sql` |
| `commerce_display` | display-service | `display/V*.sql` |
