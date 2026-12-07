# M0-01. 골격 이식 · 빈 서비스 · 로컬 기동

> 근거: [ADR-0001](../../adr/0001-inherit-trading-server-skeleton.md) · [ADR-0002](../../adr/0002-discovery-and-config-server.md) · [ADR-0007](../../adr/0007-flyway-container-outside-apps.md).
> 끝나면: 빈 서비스 일곱이 로컬에서 설정을 받아 뜨고, gateway가 라우팅한다.

## 단계

- [x] 1. trading-server의 `build-logic` · `gradle/` · `libs/{kernel,shared,contracts}` · `platform/*` · `infra/` · `./dev`를 가져와 이름을 `commerce`로 바꾼다. 거래 도메인(페이로드 · 값 타입 · `EventIds` · 배포 · 클라이언트)은 뺀다 (Claude)
- [x] 2. 서비스 일곱 뼈대: 앱 클래스, `application.yml`(이름 + Config Server import), 헥사고날 패키지(`.gitkeep`), `<Svc>ArchitectureTest`, 소비 토픽의 `KafkaTopicsConfig` (Claude)
- [x] 3. `config-repo/`: 공통 `application.yml`, 서비스별 포트(196xx) · group-id · DB · API 버전, gateway 라우트(F001 §6) (Claude)
- [x] 4. `CommerceTopics`에 F001 §7 토픽 11개, `infra/kafka/topics.txt` 생성 (Claude)
- [x] 5. `infra/init-databases.sql`(DB 7개 + `commerce_app`), `infra/db/<svc>/V1__init.sql`(`processed_event` · `outbox`), `migrate.sh`의 서비스 목록 (Claude)
- [x] 6. gateway: `GET /api/products/**` 공개, `/api/admin/**`은 `SCOPE_ADMIN` (Claude)
- [x] 7. `./gradlew build` 통과 (Claude)
- [ ] 8. `./dev up` 뒤 플랫폼 3 + 서비스 7을 띄워 Eureka 등록 · health 200 확인 (로컬 미확인. 같은 확인을 홈서버에서 했다, 아래 기록)
- [x] 8a. 로컬 JWT 키 쌍: `./dev keys`가 `.env.dev`의 `JWT_PRIVATE_KEY` · `JWT_PUBLIC_KEY`를 채우고 `up`도 부른다. gateway가 이 공개키로 부팅하는 것까지 확인 (Claude)
- [ ] 9. gateway 경유로 토큰 없는 `GET /api/products` → 서비스까지 닿고(404여도 서비스의 응답), 토큰 없는 `GET /api/orders` → 401 (로컬 미확인. 같은 확인을 홈서버에서 했다, 아래 기록)
- [ ] 10. 로컬 Postgres를 홈서버와 같은 18로 올린다: `infra/dev/compose.yml`의 `postgres:16-alpine` → 18. 데이터 디렉터리가 메이저 버전끼리 호환되지 않으므로 올린 뒤 `./dev reset`으로 다시 만든다. 그 뒤 `README.md`의 로컬 Postgres 문장에서 "지금은 16"을 지운다
- [ ] 11. `config-repo/application.yml` 2행의 주석 "값이 없는 env 에 fallback 을 두지 않는다"를 `CLAUDE.md` "인프라"의 규칙(시크릿 · 접속 정보에만 fallback을 두지 않는다. 포트 · 컨슈머 그룹 · `read-url`은 예외)에 맞춘다

토큰이 필요한 확인(회원 토큰으로 `/api/admin/products` → 403, 관리자 토큰은 통과)은 토큰을 발급하는 [M1-02](../M1-core-loop.md)로 옮겼다. M0에는 토큰 발급자가 없다.

## 확인 기준

- `./gradlew build`가 통과한다 (`TopicsFileTest` · `<Svc>ArchitectureTest` 포함).
- `./dev status`에 database 일곱의 `V1`이 적용돼 있고, 토픽 11개 + DLT 11개가 있다.

## 기록

- 단계 8 · 9는 로컬에서 하지 못했다. 작업 PC에 docker가 없어 `./dev up`을 돌리지 못했다. 같은 내용(Eureka 등록, health, `GET /api/products` → 서비스 응답, `GET /api/orders` → 401)을 홈서버에서 확인했고([M0/02](02-homeserver-deploy.md) 단계 6), M0 DoD 2 · 3은 그 확인으로 닫았다. 로컬 확인은 docker가 있는 환경에서 한다.
- 단계에 없던 일: WebAdapter의 이름 · 경로 · command/query 의존 규칙과 `@RestController` 위치 · 이름 규칙을 Konsist로 걸었다 (`ServiceArchitectureSpec`, PR #7 · #18). 규칙은 `CLAUDE.md` "서비스 내부 구조"에 있다.
