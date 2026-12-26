# M1-02. user: 가입 · 로그인 · 토큰

> 근거: [F001 §2 · §3 · §4 · §5 "감사 컬럼" · §5.1 · §6 · §9 · §11](../../design/F001-core-commerce-loop.md) · [ADR-0004](../../adr/0004-jwt-es256-gateway-verification.md) · [ADR-0006](../../adr/0006-api-version-by-header.md) · [ADR-0007](../../adr/0007-flyway-container-outside-apps.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md) · [ADR-0016](../../adr/0016-audit-columns-on-human-edited-tables.md). 선행: 00(단계 2가 이 파일의 단계 1이다) · 01의 `UserId`.
> 끝나면: 가입한 회원이 로그인해 받은 토큰으로 gateway를 지나고 `X-User-Id`가 서비스에 닿는다. 관리자 이메일로 가입한 회원의 토큰은 `/api/admin/**`을 지나고, 회원 토큰은 403이다.

`user`는 M1에서 이벤트를 내지도 받지도 않는다. outbox · 리스너 · `processed_event`를 쓰는 코드는 이 단계에 없다.

## 지금 있는 것

- `services/user-service`: `UserServiceApplication.kt`, 회원 domain(값 타입 · `UserModel` · 예외 · `UserErrorCode`)과 `UserTable`, 그 테스트와 `UserArchitectureTest`. application · web 계층은 없다. 의존성은 catalog와 같다.
- `libs/contracts/vo/UserId` (UUID 꼴, 대소문자를 가리지 않고 값을 바꾸지 않는다).
- `infra/db/user/V1__init.sql` (`processed_event` · `outbox`)과 `V2__app_user.sql`(`app_user`).
- `config-repo/user-service.yml`: 포트 19610 · `X-API-Version` · `USER_DB` · `USER_DB_READ`. `commerce.jwt` · `commerce.user`는 없다.
- gateway: 라우트 `user-service`가 `/api/users/**` · `/api/auth/**`를 넘기고, `SecurityConfig`가 `POST /api/auth/signup` · `POST /api/auth/login`을 토큰 없이 통과시킨다. 이 둘을 보는 테스트는 없다.
- env: `JWT_PRIVATE_KEY`가 `.env.dev.example` · `deploy/.env.example` · `deploy/docker-compose.yml`(user-service)에 있고 `./dev keys`가 로컬 값을 채운다.
- 본보기: catalog의 분류 생성 한 줄(`CategoryAdminCommandWebAdapter` → `CreateCategoryUseCase` → `CategoryCommandHandler` → `CategoryCommandPersistencePort` → `CategoryTable`), `shared/web/common`의 `requestValue` · `actorId` · `InvalidRequestException`, `CategoryTableTest`.

## 단계

- [ ] 1. 표 `app_user` (F001 §5.1 · §5 "감사 컬럼", ADR-0007 · ADR-0016. [00](00-persistence-tables.md) 단계 2 · 9). 코드는 PR #70으로 들어왔다
  - `infra/db/user/V2__app_user.sql`: 칸과 제약 이름은 F001 §5.1 그대로다 (`pk_app_user` · `uq_app_user_email` · `chk_app_user_email_lower` · `chk_app_user_password_hash` · `chk_app_user_role` · `chk_app_user_updated_order`). DB 기본값 · 트리거 · `_by`의 FK가 없다
  - `UserTable : Table("app_user")`(`infrastructure/adapter/outbound/persistence/user/`, `UQ_EMAIL`, `toModel` / `assign`)과 왕복 테스트 `UserTableTest`
  - 남는 일: 로컬 `./dev migrate`, 홈서버 `infra/db/migrate.sh migrate`(user-service를 배포하기 전에)
- [ ] 2. 값 타입 · 모델 · `UserErrorCode` (F001 §3 · §5.1 · §6). 코드는 PR #70으로 들어왔다
  - `domain/user/vo`: `Email`(`of()`가 앞뒤 공백을 지우고 소문자로 바꾼다) · `RawPassword`(8자 이상, UTF-8로 72바이트 이하) · `PasswordHash`. `RawPassword` · `PasswordHash`의 `toString()`은 값을 내지 않는다
  - `domain/user/enums/UserRole`, `domain/user/model/UserModel`: `signUp(userId, email, passwordHash, adminEmails, signedUpAt)`이 역할을 정하고 감사 값을 채운다 (`created_by = updated_by = userId`). `scopes`가 토큰의 `scope`가 될 역할 목록이다
  - `shared/domain/exception/UserErrorCode`(`INVALID_REQUEST` · `EMAIL_DUPLICATED` · `LOGIN_FAILED` · `USER_NOT_FOUND`)와 예외 `EmailDuplicatedException`(409) · `LoginFailedException`(401) · `UserNotFoundException`(404)
  - 남는 일: `RawPassword`의 상한을 글자 수에서 UTF-8 바이트로 바꾸고 경계 테스트(한글 24자 · 25자)를 더한다 (F001 §3 · §5.1). `shared/web/common`에 `InvalidRequestException` · `requestValue` · `actorId`를 catalog에서 복사해 둔다 (두 번째까지는 복사, CLAUDE.md "공유 모듈")
- [x] 3. 아키텍처 규칙에 `security` 포트를 더한다 (ADR-0004 "아웃바운드 포트의 접미사에 `Security`를 더한다"). 브랜치 `wt-arch-security-port-suffix`의 PR로 들어온다
  - `libs/shared`의 `ServiceArchitectureSpec` "아웃바운드 포트 이름은 인프라 접미사로 끝난다"의 표에 `"security" to "Security"`와 `"storage" to "Storage"`(ADR-0013)를 더했다. 통과하는 패키지는 `persistence` · `message` · `cache` · `client` · `storage` · `security`이고 이름은 `<접미사>Port`로 끝난다. 어댑터 쪽(outbound 패키지 · 이름)을 보는 규칙은 스펙에 없어 더한 것이 없다
  - `CLAUDE.md` "서비스 내부 구조"의 구조도 두 줄과 "아웃바운드 포트의 인프라 접미사는 고정" 줄에 `security` · `Security`(ADR-0004)를 더했다
  - `libs/shared`가 바뀌어 `:libs:shared:test`와 모든 서비스의 `*ArchitectureTest`를 돌렸다
- [ ] 4. 해시 · 서명 포트와 어댑터 (ADR-0004, F001 §5.1)
  - `application/port/outbound/security/`: `PasswordSecurityPort`(해시 만들기 · 맞는지 보기) · `TokenSecurityPort`(토큰 발급). 메서드는 일반 `fun`이다 (ADR-0018). 어댑터는 `infrastructure/adapter/outbound/security/`
  - 의존성은 `org.springframework.security:spring-security-oauth2-jose` 하나다 (`gradle/libs.versions.toml` · `services/user-service/build.gradle.kts`, 버전은 Boot BOM). `spring-boot-starter-security`를 넣지 않는다. domain · application은 이 라이브러리를 import하지 않는다
  - 해시: BCrypt, strength 10. 요청을 받은 스레드에서 그대로 돌린다 (ADR-0018). 트랜잭션 블록 안에서 부르지 않는다
  - 토큰: ES256. 클레임은 `iss = commerce-user` · `sub = userId` · `scope`(`UserModel.scopes`를 공백으로 이은 것: `USER` 또는 `USER ADMIN`) · `iat` · `exp`(`iat` + 30분) · `jti`(UUID v4, 어댑터가 만든다). 시각은 `Clock`에서 받는다. 발급 결과에 만료 시각을 함께 돌려준다 (로그인 응답의 `expiresAt`)
  - 개인키는 PEM 그대로와 `BEGIN` · `END` 줄을 뺀 base64 본문을 모두 받는다 (ADR-0004. gateway의 `JwtProperties.ecPublicKey()`가 본보기). 키를 로그 · `toString()`에 내지 않는다
  - 테스트: 해시가 원문과 다르고 맞는지 보기가 참 · 거짓을 가른다. 서명한 토큰을 짝이 되는 공개키로 검증하고 클레임을 본다 (gateway의 `SecurityConfig.jwtDecoder`와 같은 조건: ES256 · `iss` · `exp`). 다른 키로는 검증이 실패한다. 관리자의 `scope`는 `USER ADMIN`이다. PEM과 본문 한 줄이 같은 키로 읽힌다
- [ ] 5. 가입 `POST /api/auth/signup` → 201 `userId` (F001 §5.1 · §6 "`user`의 요청과 응답")
  - `AuthCommandWebAdapter`(`inbound/web/user/`, 경로 `/api/auth`, `version = "1"`). 인증은 애그리거트가 아니라 `user`의 진입점 이름이다 (F001 §3 "인증"). `SignUpUseCase` → `UserCommandHandler` → `UserCommandPersistencePort`. UseCase는 `UserCommandUseCases.kt`, persistence 포트는 `UserPersistencePorts.kt` 한 파일에 command · query를 함께 둔다 (catalog와 같다)
  - 요청 DTO의 `toCommand()`가 `Email.of()` · `RawPassword`를 만든다. 만들 수 없는 값은 400 `INVALID_REQUEST`, 읽을 수 없는 본문은 프레임워크의 400이다
  - 가입은 토큰 없이 온다. `X-User-Id`를 읽지 않고 행위자는 새 회원 자신이다 (F001 §5.1 · §6, ADR-0016)
  - 핸들러: `userId`를 UUID v4로 만든다 → 해시(트랜잭션 **밖**. 연결을 쥔 채 해시하지 않는다) → `UserModel.signUp`(시각은 `Clock`) → `write { }`에서 한 행을 넣는다
  - 이메일 중복은 미리 읽어 판단하지 않고 UNIQUE 위반을 제약 이름으로 판별한다. 판별은 핸들러가 아니라 `UserCommandPersistenceAdapter`가 한다 (`ConstraintViolations.nameOf(e) == UserTable.UQ_EMAIL` → `EmailDuplicatedException`, CLAUDE.md "예외: 번역은 경계에서". 본보기는 catalog의 `CategoryCommandPersistenceAdapter`). 핸들러에는 `try` / `catch`가 없다. 같은 이메일의 가입 둘이 동시에 와도 한쪽만 들어간다
  - 응답에 토큰 · 역할 · 감사 값을 싣지 않는다. `Idempotency-Key`는 받지 않는다 (같은 가입을 다시 보내면 409)
- [ ] 6. 로그인 `POST /api/auth/login` → 200 `accessToken` · `expiresAt` (F001 §6, ADR-0004)
  - `AuthCommandWebAdapter` · `LoginUseCase` → `UserCommandHandler`. 쓰지 않지만 명령이다: 회원 행은 `read { }`(primary)로 읽는다. 가입 직후의 로그인이 replica 지연에 걸리지 않게 `query { }`를 쓰지 않는다 (ADR-0010)
  - 요청은 가입과 같은 값 타입을 거친다 (규칙에 어긋나면 400 `INVALID_REQUEST`). 없는 이메일과 틀린 비밀번호는 같은 `LoginFailedException`(401 `LOGIN_FAILED`)이다. 응답과 로그로 둘을 가르지 않는다
  - 비밀번호 비교와 서명은 트랜잭션 밖이다. 없는 이메일에 더미 해시를 비교하지 않는다 (F001 §11)
  - 로그인은 행을 바꾸지 않는다. 비밀번호 원문 · 해시 · 토큰을 로그에 남기지 않는다
- [ ] 7. 내 정보 `GET /api/users/me` → 200 `userId` · `email` · `role` (F001 §6, ADR-0010)
  - `UserQueryWebAdapter`(경로 `/api/users`) → query UseCase(`UserQueryUseCases.kt`) → `UserQueryHandler` → `UserQueryPersistencePort`. `query { }`로 읽는다 (ADR-0010 "조회 엔드포인트별 연결")
  - `X-User-Id`를 `UserId`로 만든다. 헤더가 없으면 프레임워크의 400, 만들 수 없는 값은 400 `INVALID_REQUEST`, 행이 없으면 404 `USER_NOT_FOUND`. 서비스는 토큰을 검증하지 않고 역할도 다시 검사하지 않는다 (ADR-0004)
  - 응답은 DTO의 `from()`으로 만든다. `password_hash`와 감사 값은 싣지 않는다 (ADR-0016)
- [ ] 8. 설정 (CLAUDE.md "인프라", ADR-0004, F001 §5.1)
  - `config-repo/user-service.yml`: `commerce.jwt`(`issuer: commerce-user`, 개인키 `${JWT_PRIVATE_KEY}`, 수명 30분)와 `commerce.user.admin-emails: ${USER_ADMIN_EMAILS}`. 두 env에 fallback을 두지 않는다 (없으면 부팅 실패가 정상. 관리자 없이 띄우려면 `USER_ADMIN_EMAILS=`). 저장소가 정한 값(발급자 · 수명)은 값 그대로 적는다
  - 설정 클래스는 `shared/infrastructure/config`. 관리자 이메일은 쉼표로 나눠 항목마다 `Email.of()`를 거친 `Set<Email>`로 만든다. 키나 이메일을 읽지 못하면 부팅이 실패한다
  - `USER_ADMIN_EMAILS`를 `.env.dev.example` · `deploy/.env.example` · `deploy/docker-compose.yml`(user-service) · README의 env 표에 더한다. `JWT_PRIVATE_KEY`는 이미 있다
  - 서비스에 보안 필터 체인이 생기지 않는지 첫 부팅과 WebAdapter 테스트(토큰 없는 `POST /api/auth/signup`이 401이 아니다)로 본다
- [ ] 9. gateway 확인 (ADR-0004, F001 §6)
  - `SecurityConfig`와 `config-repo/api-gateway.yml`은 고칠 것이 없다 (위 "지금 있는 것"). 테스트만 더한다: `UserRouteTest`(`CatalogAdminRouteTest`와 같은 꼴, 진짜 `api-gateway.yml`을 읽는다)
  - 토큰 없는 `POST /api/auth/signup` · `POST /api/auth/login`이 user에 닿는다. 같은 경로의 다른 메서드와 `/api/auth/` 아래의 다른 경로는 401이다
  - `GET /api/users/me`는 토큰이 없으면 401, 회원 토큰이면 `X-User-Id`가 토큰의 `sub`다. 클라이언트가 보낸 `X-User-Id`는 지워진다
  - 토큰 없이 통과한 가입 · 로그인 요청에는 `X-User-Id`가 없다 (클라이언트가 보낸 것도 지워진다)
- [ ] 10. 테스트 관점 (CLAUDE.md "서비스 내부 구조"의 테스트 규칙)
  - 이름은 한국어다: `@DisplayName("회원 명령 핸들러")`, `test("~면 ~다")`
  - 핸들러는 진짜 PostgreSQL로 본다 (`UserCommandHandlerTest` · `UserQueryHandlerTest`). 표 · 트랜잭션 · 모델은 mock하지 않는다. `Clock`은 고정한다. 해시 · 서명은 진짜 어댑터를 쓰거나 손으로 쓴 가짜를 쓴다
  - 가입: 행의 감사 값(`created_by = updated_by = user_id`, `updated_at = created_at = Clock`), 이메일이 소문자로 들어간다, 대소문자만 다른 이메일의 두 번째 가입은 409, 관리자 목록의 이메일은 `ADMIN`, 그 밖은 `USER`, 저장된 해시가 원문이 아니다
  - 로그인: 맞으면 토큰의 `sub` · `scope` · `exp`와 응답의 `expiresAt`이 같다, 틀린 비밀번호와 없는 이메일이 같은 401 · 같은 코드, 대문자로 적은 이메일로도 로그인된다
  - 내 정보: 자기 행, 없는 회원 404, 응답에 해시 · 감사 값이 없다
  - WebAdapter: status(201 · 200 · 400 · 401 · 404 · 409)와 응답 본문의 틀(`data` · `error`, F001 §6 "응답 본문"), 지원하지 않는 `X-API-Version`(ADR-0006)
  - `UserArchitectureTest`가 통과한다 (이름 · 경로 · command/query 의존, `security` 포트의 접미사, 주석 없음)
- [ ] 11. 확인: 아래 "확인 기준"과 "직접 띄워 보기"

## 구현 때 정할 것

- 내 정보 조회의 query UseCase 이름.

## 사용자가 할 일

남은 것이 없다. `ServiceArchitectureSpec`의 `security` · `storage` 접미사와 `CLAUDE.md`의 구조도 · 접미사 줄은 단계 3에서 끝났다.

## 확인 기준

- `./gradlew :services:user-service:test :platform:api-gateway:test` 통과.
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

관리자 토큰은 관리자 이메일을 `.env.dev`의 `USER_ADMIN_EMAILS`에 넣고 그 이메일로 가입 · 로그인해 받는다.

## 이어지는 일

이 단계가 끝나야 할 수 있는 일이다. 이 단계의 범위는 아니다.

- 콘솔의 로그인 연결: [M4-06](../M4/06-gateway.md) 단계 5 (로그인 · 가입, 토큰 저장 · 만료, `Authorization` 헤더). 지금 콘솔의 로그인은 형식만 보는 더미이고 역할을 이메일로 정한다. 단계 6 · 7(회원 · 관리자 기능)도 토큰이 있어야 한다.
- 관리자 API로 넣는 시드: `infra/seed/seed.sh`와 전시의 시드 스크립트([M5-00](../M5/00-decisions.md) 정한 것 7)는 `POST /api/auth/login`으로 받은 관리자 토큰으로 gateway의 `/api/admin/**`을 부른다. 관리자 회원이 가입돼 있어야 돈다.
- 운영에서 관리자 API 확인: 홈서버 `commerce_user`에 V2 적용(`infra/db/migrate.sh`) → 관리자 이메일 env → user-service 배포 → 관리자 가입 · 로그인 → gateway 경유로 `/api/admin/**`. catalog 관리자 명령의 `updated_by`에 그 관리자의 `userId`가 남는지 본다 (ADR-0016).
- [M1 계획](../M1-core-loop.md) 단계 04 이후: `cart` · `order` · `payment` · `shipping`의 회원 API가 `X-User-Id`를 받는다.

## 기록

- 비밀번호의 상한 (2026-12-26): 72바이트를 넘으면 400으로 거절하기로 정했다 (사용자 결정, F001 §3 · §5.1). `spring-security-crypto` 7.2.0의 `BCryptPasswordEncoder`를 돌려 보니 `encode`는 73바이트에서 `IllegalArgumentException`을 내고, `matches`는 73바이트를 앞 72바이트의 해시와 비교해 `true`를 준다. 값 타입에서 막지 않으면 가입은 500이고 로그인은 뒤에 글자가 더 붙은 비밀번호를 받는다.
- 단계 3: 스펙의 접미사 표에 `storage`도 없었다. catalog에 `storage` 포트 · 어댑터가 아직 없어서(ADR-0013의 올리기는 구현 전) 걸린 적이 없었을 뿐이고, 예외로 빠져 있던 것은 아니다. `security`와 함께 더했다. catalog에 임시 포트를 두어 확인했다: `security` · `storage` 패키지의 `ProbeSecurityPort` · `ProbeStoragePort`는 통과하고 `ProbeHasher` · `ProbeStore`는 "아웃바운드 포트 이름은 인프라 접미사로 끝난다"에서 실패한다. 임시 파일은 지웠다.
- 단계 3: 스펙은 이름이 `<접미사>Port`로 끝나기를 요구한다. ADR-0013 결정 문장은 저장소 포트를 `<이름>Storage`로 적었는데, 스펙대로면 `<이름>StoragePort`다. ADR의 문장은 이 PR에서 고치지 않았다.
