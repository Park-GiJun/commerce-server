# M1-02. user: 가입 · 로그인 · 토큰

> 근거: [F001 §3 · §4 · §5 "감사 컬럼" · §5.1 · §6 · §9](../../design/F001-core-commerce-loop.md) · [ADR-0004](../../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0006](../../adr/0006-api-version-by-header.md) · [ADR-0007](../../adr/0007-flyway-container-outside-apps.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md) · [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md). 선행: 00(단계 2가 이 파일의 단계 1이다) · 01의 `UserId`.
> 끝나면: 가입한 회원이 로그인해 받은 토큰으로 gateway를 지나고 `X-User-Id`가 서비스에 닿는다. 관리자 이메일로 가입한 회원의 토큰은 `/api/admin/**`을 지나고, 회원 토큰은 403이다.

`user`는 M1에서 이벤트를 내지도 받지도 않는다. outbox · 리스너 · `processed_event`를 쓰는 코드는 이 단계에 없다.

## 지금 있는 것

- `services/user-service`: `UserServiceApplication.kt`와 빈 패키지, `UserArchitectureTest`. 의존성은 catalog와 같다.
- `libs/contracts/vo/UserId` (UUID 꼴, 대소문자를 가리지 않고 값을 바꾸지 않는다).
- `infra/db/user/V1__init.sql` (`processed_event` · `outbox`). 다음 번호는 V2다.
- `config-repo/user-service.yml`: 포트 19610 · `X-API-Version` · `USER_DB` · `USER_DB_READ`. `commerce.jwt` · `commerce.user`는 없다.
- gateway: 라우트 `user-service`가 `/api/users/**` · `/api/auth/**`를 넘기고, `SecurityConfig`가 `POST /api/auth/signup` · `POST /api/auth/login`을 토큰 없이 통과시킨다. 이 둘을 보는 테스트는 없다.
- env: `JWT_PRIVATE_KEY`가 `.env.dev.example` · `deploy/.env.example` · `deploy/docker-compose.yml`(user-service)에 있고 `./dev keys`가 로컬 값을 채운다.
- 본보기: catalog의 분류 생성 한 줄(`CategoryAdminCommandWebAdapter` → `CreateCategoryUseCase` → `CategoryCommandHandler` → `CategoryCommandPersistencePort` → `CategoryTable`), `shared/web/common`의 `requestValue` · `actorId` · `InvalidRequestException`, `CategoryTableTest`.

## 단계

"확정 전 N"은 아래 "정해야 하는 것"의 N번이다. 답이 정해지면 F001 · ADR을 먼저 고치고 이 표시를 지운다.

- [ ] 1. 표 `app_user` (F001 §5.1 · §5 "감사 컬럼", ADR-0007 · ADR-0016. [00](00-persistence-tables.md) 단계 2 · 9)
  - `infra/db/user/V2__app_user.sql`. V1은 고치지 않는다. 컬럼: `user_id` · `email` · `password_hash` · `role` · `created_at` · `created_by` · `updated_at` · `updated_by`. 전부 NOT NULL이고 DB 기본값 · 트리거를 두지 않는다 (시각은 앱이 `Clock`으로 넣는다)
  - 제약 이름을 붙인다 (판별은 `ConstraintViolations.nameOf`): `pk_app_user`, `uq_app_user_email`, `chk_app_user_email_lower`(`email = lower(email)`, 소문자로 정규화한 값만 들어온다), `chk_app_user_role`(`role IN ('USER','ADMIN')`), `chk_app_user_updated_order`(`updated_at >= created_at`)
  - 타입: `user_id` · `created_by` · `updated_by`는 `VARCHAR(36)`(catalog의 `_by`와 같다), `role`은 `VARCHAR(16)`(enum은 `VARCHAR` + `enumerationByName`), `email`의 길이는 확정 전 5, `password_hash`의 길이는 확정 전 1
  - `_by`에 FK를 두지 않는다. 가입한 행은 `created_by = updated_by = user_id`다 (F001 §5.1). 이 등식을 CHECK로 걸지는 않는다 (회원을 고치는 명령이 생기면 `updated_by`가 달라질 수 있다)
  - `UserTable : Table("app_user")`를 `infrastructure/adapter/outbound/persistence/user/`에 둔다. 애그리거트 이름은 `user`이고 표 이름만 `app_user`다. `UserRole`은 `domain/user/enums`
  - 왕복 테스트 `UserTableTest`(진짜 PostgreSQL, `TestDatabase`): 넣고 읽기, 같은 이메일 거절(`uq_app_user_email`), 대문자가 섞인 이메일 거절, 모르는 역할 거절, `updated_at < created_at` 거절
  - 로컬은 `./dev migrate`, 홈서버는 `infra/db/migrate.sh migrate`(배포 전에)
- [ ] 2. 값 타입 · 모델 · `UserErrorCode` (F001 §3 · §6, CLAUDE.md "도메인 값 규칙" · "예외")
  - `domain/user/vo`: `Email`(확정 전 5) · 비밀번호 원문 · 비밀번호 해시의 값 타입. 한 서비스 안의 값이라 `libs/contracts`에 두지 않는다. 비밀번호 원문 · 해시의 `toString()`은 값을 내지 않는다 (로그에 남지 않게)
  - `domain/user/model/UserModel`: `userId` · `email` · `passwordHash` · `role` · 감사 값 넷. `create(...)`가 시각과 `userId`를 인자로 받아 `updated_* = created_*`, `created_by = userId`로 채운다. `Instant.now()` · 난수를 부르지 않는다 (F001 §9-10)
  - 역할 판정은 순수 함수다: 이메일과 관리자 이메일 목록을 받아 `ADMIN` 또는 `USER`. 가입 때 한 번 정하고 바꾸는 명령은 없다 (F001 §5.1). 토큰의 `scope`는 역할에서 만든다: `USER` → `USER`, `ADMIN` → `USER ADMIN` (ADR-0004)
  - `shared/domain/exception/UserErrorCode`(HTTP status를 넣지 않는다)와 예외(`domain/user/exception`): 이름은 확정 전 6. 가입 이메일 중복은 `ConflictException`(409), 로그인 실패는 `UnauthorizedException`(401) (F001 §6 "status만 정한 넷"). 정한 이름을 F001 §6 오류 표에 더한다 ([M1 계획](../M1-core-loop.md) "단계")
  - `shared/web/common`에 `InvalidRequestException` · `requestValue` · `actorId`를 catalog에서 복사해 둔다 (두 번째까지는 복사, CLAUDE.md "공유 모듈")
  - 단위 테스트: 값 타입의 경계, 역할 판정(대소문자 · 앞뒤 공백 · 빈 목록), `UserModel.create`의 감사 값
- [ ] 3. 해시 · 서명 포트 (확정 전 1 · 2 · 3 · 9 · 10)
  - 비밀번호 해시(만들기 · 맞는지 보기)와 토큰 서명은 application이 포트로 부르고 어댑터가 라이브러리를 쓴다. domain은 순수 Kotlin이고 application은 Spring을 import하지 않는다 (`UserArchitectureTest`)
  - 지금 `ServiceArchitectureSpec`의 "아웃바운드 포트 이름은 인프라 접미사로 끝난다"는 `persistence` · `message` · `cache` · `client` 패키지의 포트만 통과시킨다. 포트의 패키지 · 접미사(확정 전 3)를 정하고 `libs/shared`의 스펙과 CLAUDE.md의 접미사 목록을 먼저 고친다
  - 토큰: ES256, 클레임은 `iss = commerce-user` · `sub = userId` · `scope` · `iat` · `exp`(`iat` + 30분) · `jti` (ADR-0004). 시각은 `Clock`에서 받는다. 개인키는 설정에서만 읽고 로그 · `toString()`에 내지 않는다 (gateway의 `JwtProperties`가 본보기)
  - 해시는 CPU를 오래 쓴다. 어댑터가 이벤트 루프 밖(`Dispatchers.Default`)에서 돌리고, 핸들러는 트랜잭션 **밖**에서 부른다 (연결을 쥔 채 해시하지 않는다)
  - 테스트: 해시한 값이 원문과 다르고 맞는지 보기가 참 · 거짓을 가른다. 서명한 토큰을 짝이 되는 공개키로 검증하고 클레임을 본다 (gateway의 `SecurityConfig.jwtDecoder`와 같은 조건: ES256 · `iss` · `exp`). 다른 키로는 검증이 실패한다. 관리자의 `scope`는 `USER ADMIN`이다
- [ ] 4. 가입 `POST /api/auth/signup` → 201 `userId` (F001 §6, 확정 전 4 · 5 · 7 · 10)
  - `AuthCommandWebAdapter`(`inbound/web/user/`, 경로 `/api/auth`, `version = "1"`). 인증은 애그리거트가 아니라 `user`의 진입점 이름이다 (F001 §3 "인증"). `SignUpUseCase` → `UserCommandHandler` → `UserCommandPersistencePort`. UseCase는 `UserCommandUseCases.kt`, persistence 포트는 `UserPersistencePorts.kt` 한 파일에 command · query를 함께 둔다 (catalog와 같다)
  - 요청 DTO의 `toCommand()`가 값 타입을 만든다. 만들 수 없는 값은 400 `INVALID_REQUEST`, 읽을 수 없는 본문은 프레임워크의 400이다 (F001 §6 오류 표)
  - 가입은 토큰 없이 온다. `X-User-Id`를 읽지 않고 행위자는 새 회원 자신이다 (F001 §5.1 · §6, ADR-0016)
  - 핸들러: 해시(트랜잭션 밖) → `write { }`에서 한 행을 넣는다. 이메일 중복은 미리 읽어 판단하지 않고 UNIQUE 위반(`uq_app_user_email`)을 제약 이름으로 판별해 409로 바꾼다. 같은 이메일의 가입 둘이 동시에 와도 한쪽만 들어간다
  - 응답에 토큰 · 감사 값을 싣지 않는다. 가입 뒤 로그인은 따로 부른다 (F001 §6: 201 `userId`)
  - `Idempotency-Key`는 받지 않는다 (F001 §6: 돈 · 재고를 바꾸는 쓰기만 필수다). 같은 가입을 다시 보내면 409다
- [ ] 5. 로그인 `POST /api/auth/login` → 200 `accessToken` (F001 §6, ADR-0004, 확정 전 6 · 7 · 11)
  - `AuthCommandWebAdapter` · `LoginUseCase` → `UserCommandHandler`. 쓰지 않지만 명령이다: 회원 행은 `read { }`(primary)로 읽는다. 가입 직후의 로그인이 replica 지연에 걸리지 않게 `query { }`를 쓰지 않는다 (ADR-0010)
  - 이메일은 가입과 같은 정규화를 거친다. 없는 이메일과 틀린 비밀번호는 같은 401 · 같은 코드다. 응답과 로그로 둘을 가르지 않는다
  - 비밀번호 비교와 서명은 트랜잭션 밖이다
  - 비밀번호 원문 · 해시 · 토큰을 로그에 남기지 않는다
- [ ] 6. 내 정보 `GET /api/users/me` → 200 (F001 §6, ADR-0010, 확정 전 6 · 7)
  - `UserQueryWebAdapter`(경로 `/api/users`) · `GetMyUserUseCase`(이름은 만들 때 정한다) → `UserQueryHandler` → `UserQueryPersistencePort`. `query { }`로 읽는다 (ADR-0010 "조회 엔드포인트별 연결")
  - `X-User-Id`를 `UserId`로 만든다. 헤더가 없으면 프레임워크의 400, 만들 수 없는 값은 400 `INVALID_REQUEST`. 서비스는 토큰을 검증하지 않고 역할도 다시 검사하지 않는다 (ADR-0004)
  - 응답은 DTO의 `from()`으로 만든다. `password_hash`와 감사 값은 싣지 않는다 (ADR-0016)
- [ ] 7. 설정 (CLAUDE.md "인프라", ADR-0004, 확정 전 8 · 9)
  - `config-repo/user-service.yml`: `commerce.jwt`(`issuer: commerce-user`, 개인키는 `${JWT_PRIVATE_KEY}`, 수명 30분)와 `commerce.user.admin-emails`. 시크릿과 관리자 이메일에는 fallback을 두지 않는다 (값이 없으면 부팅 실패가 정상). 저장소가 정한 값(발급자 · 수명)은 값 그대로 적는다
  - 설정 클래스는 `shared/infrastructure/config`. 키를 읽지 못하면 부팅이 실패한다
  - 관리자 이메일의 env를 `.env.dev.example` · `deploy/.env.example` · `deploy/docker-compose.yml`(user-service)에 더한다. `JWT_PRIVATE_KEY`는 이미 있다
  - `services/user-service/build.gradle.kts`와 `gradle/libs.versions.toml`: 해시 · 서명 라이브러리(확정 전 1 · 2). 서비스에 보안 필터 체인이 생기지 않는지 첫 부팅과 WebAdapter 테스트(토큰 없는 `POST /api/auth/signup`이 401이 아니다)로 본다
- [ ] 8. gateway 확인 (ADR-0004, F001 §6)
  - `SecurityConfig`와 `config-repo/api-gateway.yml`은 고칠 것이 없다 (위 "지금 있는 것"). 테스트만 더한다: `UserRouteTest`(`CatalogAdminRouteTest`와 같은 꼴, 진짜 `api-gateway.yml`을 읽는다)
  - 토큰 없는 `POST /api/auth/signup` · `POST /api/auth/login`이 user에 닿는다. 같은 경로의 다른 메서드와 `/api/auth/` 아래의 다른 경로는 401이다
  - `GET /api/users/me`는 토큰이 없으면 401, 회원 토큰이면 `X-User-Id`가 토큰의 `sub`다. 클라이언트가 보낸 `X-User-Id`는 지워진다
  - 토큰 없이 통과한 가입 · 로그인 요청에는 `X-User-Id`가 없다 (클라이언트가 보낸 것도 지워진다)
- [ ] 9. 테스트 관점 (CLAUDE.md "서비스 내부 구조"의 테스트 규칙)
  - 이름은 한국어다: `@DisplayName("회원 명령 핸들러")`, `test("~면 ~다")`
  - 핸들러는 진짜 PostgreSQL로 본다 (`UserCommandHandlerTest` · `UserQueryHandlerTest`). 표 · 트랜잭션 · 모델은 mock하지 않는다. `Clock`은 고정한다. 해시 · 서명은 진짜 어댑터를 쓰거나 손으로 쓴 가짜를 쓴다
  - 가입: 행의 감사 값(`created_by = updated_by = user_id`, `updated_at = created_at = Clock`), 이메일이 소문자로 들어간다, 대소문자만 다른 이메일의 두 번째 가입은 409, 관리자 목록의 이메일은 `ADMIN`, 그 밖은 `USER`, 저장된 해시가 원문이 아니다
  - 로그인: 맞으면 토큰의 `sub` · `scope` · `exp`, 틀린 비밀번호와 없는 이메일이 같은 401, 대문자로 적은 이메일로도 로그인된다
  - 내 정보: 자기 행, 없는 회원 404, 응답에 해시 · 감사 값이 없다
  - WebAdapter: status(201 · 200 · 400 · 401 · 409)와 응답 본문의 틀(`data` · `error`, F001 §6 "응답 본문"), 지원하지 않는 `X-API-Version`(ADR-0006)
  - `UserArchitectureTest`가 통과한다 (이름 · 경로 · command/query 의존, 주석 없음)
- [ ] 10. 확인: 아래 "확인 기준"과 "직접 띄워 보기"

## 정해야 하는 것

F001 · ADR이 정하지 않아 구현 전에 정한다. 추천안은 **확정 전**이다. 정해지면 설계 문서를 먼저 고친다.

| # | 무엇 | 추천안 | 고칠 문서 |
|---|---|---|---|
| 1 | 비밀번호 해시 방식 | BCrypt, strength 10 (`spring-security-crypto`의 `BCryptPasswordEncoder`). 해시는 60자라 `password_hash VARCHAR(100)` | F001 §5.1 |
| 2 | 서명 라이브러리 | `org.springframework.security:spring-security-oauth2-jose` 하나 (Nimbus JOSE와 `spring-security-crypto`가 따라온다, 버전은 Boot BOM). `starter-security`는 넣지 않는다 | 단계 파일 기록 |
| 3 | 해시 · 서명 포트의 자리 | 새 아웃바운드 종류 `port/outbound/security/`, 접미사 `Security`: `PasswordSecurityPort` · `TokenSecurityPort`. 어댑터는 `adapter/outbound/security/` | CLAUDE.md "서비스 내부 구조", `ServiceArchitectureSpec` |
| 4 | 비밀번호 규칙 | 8~64자, 공백을 뺀 출력 가능한 ASCII(`0x21`~`0x7E`)만. 조합 규칙 없음, trim하지 않는다. 어긋나면 400 `INVALID_REQUEST` | F001 §2 · §3 |
| 5 | 이메일 규칙 | 앞뒤 공백을 지우고 소문자로 바꾼 뒤 254자 이하, `[^@\s]+@[^@\s]+\.[^@\s]+`. `email VARCHAR(254)` | F001 §3 · §5.1 |
| 6 | `UserErrorCode`의 이름 | `INVALID_REQUEST`(400) · `EMAIL_DUPLICATED`(409) · `LOGIN_FAILED`(401) · `USER_NOT_FOUND`(404, 토큰의 회원 행이 없다) | F001 §6 오류 표 |
| 7 | 응답의 칸 | 가입 `userId` / 로그인 `accessToken` · `expiresAt`(UTC 시각, 토큰의 `exp`) / 내 정보 `userId` · `email` · `role` | F001 §6 |
| 8 | 관리자 이메일의 env | `commerce.user.admin-emails: ${USER_ADMIN_EMAILS}`. 쉼표로 나누고 앞뒤 공백을 지워 소문자로 비교한다. fallback 없음 (관리자 없이 띄우려면 빈 값을 명시한다) | F001 §5.1, README의 env 표 |
| 9 | `JWT_PRIVATE_KEY`의 형식 | PEM 그대로와 `BEGIN` · `END` 줄을 뺀 base64 본문 한 줄을 모두 받는다 (gateway의 `JwtProperties`와 같다). ADR-0004는 "PKCS#8 PEM"이라고만 적었고 env 예시 · `./dev keys`는 본문 한 줄이다 | ADR-0004 |
| 10 | `user_id` · `jti` 만들기 | 둘 다 UUID v4. `user_id`는 핸들러가 만들어 `UserModel.create`에 넘기고 `jti`는 토큰 어댑터가 만든다 | F001 §5.1 |
| 11 | 로그인 응답 시간 맞추기 (없는 이메일도 더미 해시와 비교) | M1에서는 하지 않는다. 가입의 409가 이미 가입 여부를 드러낸다 | F001 §11 |
| 12 | M1에 없는 것 | 로그아웃 · 토큰 폐기, 비밀번호 변경 · 찾기, 로그인 시도 제한 · 잠금, 이메일 인증, 회원 탈퇴 | F001 §11 |

이미 문서에 답이 있는 것:

| 무엇 | 답 | 근거 |
|---|---|---|
| 토큰 수명 · 갱신 | 30분, 갱신 토큰 없음 | ADR-0004 |
| 클레임 · 서명 | ES256. `iss` · `sub` · `scope` · `iat` · `exp` · `jti` | ADR-0004 |
| 가입 직후 자동 로그인 | 없다. 가입은 201 `userId`만 준다 | F001 §6 |
| 가입 행의 `created_by` | 새 회원 자신 (`created_by = updated_by = user_id`) | F001 §5.1, ADR-0016 |
| 관리자 지정 | 설정 `commerce.user.admin-emails`의 이메일로 가입한 회원. 가입 때 한 번 | F001 §5.1 |
| 내 정보 조회의 연결 | `query { }` (replica) | ADR-0010 |
| 서비스의 토큰 검증 · 역할 검사 | 하지 않는다. gateway가 한다 | ADR-0004, F001 §4 |

## 확인 기준

- `./gradlew :services:user-service:test :platform:api-gateway:test` 통과. 아키텍처 스펙을 고쳤으면(단계 3) `:libs:shared:test`와 다른 서비스의 `*ArchitectureTest`도 돌린다.
- 가입 · 로그인 · 내 정보의 핸들러 테스트가 진짜 PostgreSQL에서 돈다.
- user-service가 서명한 토큰이 gateway의 검증(ES256 · `iss` · `exp`)을 통과한다.
- gateway 경유: 회원 토큰으로 `GET /api/admin/products`는 403, 관리자 토큰은 통과한다 ([M0-01](../M0/01-skeleton.md) 단계 9에서 옮겨 온 확인, [M1 계획](../M1-core-loop.md) "진행 순서" 2).

## 직접 띄워 보기

```bash
./dev up
set -a; . ./.env.dev; set +a
./gradlew :platform:config-server:bootRun        # 터미널 1
./gradlew :platform:discovery-server:bootRun     # 터미널 2
./gradlew :platform:api-gateway:bootRun          # 터미널 3 (앞의 둘이 뜬 뒤)
./gradlew :services:user-service:bootRun         # 터미널 4
./gradlew :services:catalog-service:bootRun      # 터미널 5 (관리자 경로 확인용)

curl -s -X POST localhost:19600/api/auth/signup -H 'Content-Type: application/json' -d '{"email":"buyer@example.com","password":"..."}'
curl -s -X POST localhost:19600/api/auth/login  -H 'Content-Type: application/json' -d '{"email":"buyer@example.com","password":"..."}'
curl -s localhost:19600/api/users/me -H "Authorization: Bearer $TOKEN"
curl -s -o /dev/null -w '%{http_code}\n' localhost:19600/api/admin/products -H "Authorization: Bearer $TOKEN"        # 403
curl -s -o /dev/null -w '%{http_code}\n' localhost:19600/api/admin/products -H "Authorization: Bearer $ADMIN_TOKEN"  # 200
```

관리자 토큰은 관리자 이메일(확정 전 8)을 `.env.dev`에 넣고 그 이메일로 가입 · 로그인해 받는다.

## 이어지는 일

이 단계가 끝나야 할 수 있는 일이다. 이 단계의 범위는 아니다.

- 콘솔의 로그인 연결: [M4-06](../M4/06-gateway.md) 단계 5 (로그인 · 가입, 토큰 저장 · 만료, `Authorization` 헤더). 지금 콘솔의 로그인은 형식만 보는 더미이고 역할을 이메일로 정한다. 단계 6 · 7(회원 · 관리자 기능)도 토큰이 있어야 한다.
- 관리자 API로 넣는 시드: `infra/seed/seed.sh`와 전시의 시드 스크립트([M5-00](../M5/00-decisions.md) 정한 것 7)는 `POST /api/auth/login`으로 받은 관리자 토큰으로 gateway의 `/api/admin/**`을 부른다. 관리자 회원이 가입돼 있어야 돈다.
- 운영에서 관리자 API 확인: 홈서버 `commerce_user`에 V2 적용(`infra/db/migrate.sh`) → 관리자 이메일 env → user-service 배포 → 관리자 가입 · 로그인 → gateway 경유로 `/api/admin/**`. catalog 관리자 명령의 `updated_by`에 그 관리자의 `userId`가 남는지 본다 (ADR-0016).
- [M1 계획](../M1-core-loop.md) 단계 04 이후: `cart` · `order` · `payment` · `shipping`의 회원 API가 `X-User-Id`를 받는다.

## 기록
