# infra/db

서비스별 스키마 마이그레이션. **서비스는 스키마를 올리지 않는다.** 앱 바깥의 Flyway 컨테이너(`flyway/flyway`)가 `infra/db/migrate.sh`로 적용한다 ([ADR-0007](../../docs/adr/0007-flyway-container-outside-apps.md)). 서비스에는 JDBC 드라이버가 들어가지 않는다 (`r2dbc-postgresql`만).

로컬은 저장소 루트의 `./dev up`이 DB 생성 · 마이그레이션 · 토픽까지 한 번에 한다. 홈서버 배포 절차는 아직 없다 ([M0](../../docs/plan/M0-bootstrap.md)).

## 적용 순서 (공유 Postgres)

1. DB · 롤 생성 (admin superuser로 한 번):

   ```
   psql -h <host> -p 5432 -U "$DB_ADMIN_USER" -d <기존 database> \
        -v app_password="$DB_PASSWORD" -f infra/init-databases.sql
   ```

2. 마이그레이션 (일곱 database에 **`commerce_app`으로**, 아직 적용하지 않은 `V*.sql`만 번호 순으로):

   ```
   bash infra/db/migrate.sh --env-file <env 파일> --network <망> migrate            # 일곱 database 모두
   bash infra/db/migrate.sh --env-file <env 파일> --network <망> migrate order      # 하나만
   bash infra/db/migrate.sh --env-file <env 파일> --network <망> info               # 이력 · 대기 중
   ```

   주소와 자격증명은 앱과 같은 env(`DB_USERNAME` · `DB_PASSWORD` · `USER_DB` … `SHIPPING_DB`, `host:port/database`)에서 읽는다. `--network`는 그 host에 닿는 docker 망이다. admin으로 적용하면 표 소유자가 admin이 되어 앱이 `permission denied`로 실패하므로 `DB_USERNAME`은 `commerce_app`이어야 한다.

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
