# M5-01. 골격: display-service 모듈 · gateway 라우트 · DB

> 근거: [ADR-0012](../../adr/0012-display-service.md) · [F002 §4 · §6](../../design/F002-display-main.md) · [ADR-0004](../../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0007](../../adr/0007-flyway-container-outside-apps.md). 선행: [00](00-decisions.md).
> 끝나면: `display-service`가 빈 골격으로 빌드되고, gateway가 `/api/display/**` · `/api/admin/display/**`를 넘기고, 로컬에 `commerce_display`가 생긴다.

## 단계

- [x] 1. 모듈 `services/display-service`(포트 19624, 패키지 `com.gijun.commerce.display`): 빌드 파일 · `DisplayServiceApplication` · 패키지 골격 · `DisplayArchitectureTest`. 기준은 `catalog-service`다
- [x] 2. `config-repo/display-service.yml`: 포트 · 버전 헤더 · 컨슈머 그룹 `commerce-display-service` · `DISPLAY_DB` · `DISPLAY_DB_READ` · `commerce.display.copy-backfill-page-size` · `copy-backfill-retry-interval` · `catalog-client-timeout`. `bucket-sweep-interval`은 08에서 더한다
- [x] 3. `KafkaTopicsConfig`: `product.published`와 그 DLT를 요구한다. `order.paid`는 07에서 더한다 ([00](00-decisions.md) 2)
- [x] 4. gateway: 라우트 `display-service`(`/api/display/**` · `/api/admin/display/**`), `SecurityConfig`에서 `GET /api/display/**`는 인증 없이, `/api/display/recommendations/**`는 인증을 요구한다 (더 좁은 규칙이 앞). `DisplayRouteTest`
- [x] 5. DB: `infra/init-databases.sql`에 `commerce_display`, `infra/db/display/V1__init.sql`(`processed_event` · `outbox`), `migrate.sh`의 대상, `.env.dev.example`의 `DISPLAY_DB`
- [x] 6. `./dev up`: 이미 떠 있던 로컬 Postgres에도 없는 database를 만들고(`init-databases.sql`을 다시 돌린다), `.env.dev`에 `DISPLAY_DB`가 없으면 채운다
- [x] 7. 문서: `CLAUDE.md`(모듈 표 · DB 수), `README.md`, ADR-0006 · ADR-0007 · ADR-0010의 서비스 · database · 풀 수, `config-repo/application.yml`의 풀 주석, `infra/db/README.md`
- [x] 8. 홈서버 배포 등록(compose · `deploy.sh` · env 예시 · `deploy/README.md`) → 10의 앞부분 ([00](00-decisions.md) 3). [10](10-verify.md) 단계 3 · 4에서 끝났다
- [ ] 9. `order.order.paid.v1`의 보존 90일(`CommerceTopics` · `topics.txt` · `create-topics.sh`) → 07 ([00](00-decisions.md) 2)

## 확인 기준

- `./gradlew :services:display-service:test :platform:api-gateway:test`가 통과한다.
- `./dev up` 뒤 `./dev psql display`로 `processed_event` · `outbox`가 보인다.

## 알고 쓴다

- 이미 `.env.dev`가 있는 로컬은 `./dev up`을 한 번 돌려야 `DISPLAY_DB`가 채워진다. 그 전의 `./dev migrate`는 "DISPLAY_DB 가 필요하다"로 멈춘다.
- 홈서버의 `infra/db/migrate.sh migrate`(대상 없이)도 env 파일에 `DISPLAY_DB`가 생기기 전에는 같은 이유로 멈춘다. 그 전에는 대상을 적어 돌린다 (`migrate catalog`).
