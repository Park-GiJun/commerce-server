# ADR-0004. 접근 토큰은 user-service가 ES256으로 서명하고 gateway가 공개키로 검증한다

- 상태: Accepted · 2026-12-04
- 관련: [F001 §4 · §5.1 · §6](../design/F001-core-commerce-loop.md), [ADR-0006](0006-api-version-by-header.md), `CLAUDE.md` "인증 (gateway)"

## 맥락
- 토큰 발급은 `user-service`, 검증은 gateway 한 곳이다. 두 프로세스가 서명 키를 어떻게 나눌지 정해야 한다.
- 관리자 경로(`/api/admin/**`)가 있어 역할을 토큰에 담아야 한다.
- 시크릿은 env로만 받고 fallback을 두지 않는다.

## 결정
- **서명은 ES256(ECDSA P-256)이다.** 개인키는 `user-service`만 env `JWT_PRIVATE_KEY`(PKCS#8)로, gateway는 공개키를 env `JWT_PUBLIC_KEY`(X.509 SubjectPublicKeyInfo)로 갖는다.
- 두 env의 값은 PEM 그대로이거나 PEM에서 `BEGIN` · `END` 줄을 뺀 base64 본문 한 줄이다. 읽는 쪽은 둘 다 받는다: 경계 줄과 공백 · 줄바꿈을 지우고 base64로 푼다. env 예시와 `./dev keys`는 본문 한 줄을 쓴다.
- **gateway는 런타임에 `user-service`를 부르지 않는다.** JWKS 엔드포인트를 두지 않는다.
- 클레임: `iss = commerce-user`, `sub = userId`, `scope`(`USER` 또는 `USER ADMIN`, 공백으로 나눈다), `iat`, `exp`, `jti`.
- **접근 토큰 수명은 30분**, 갱신 토큰은 두지 않는다.
- 로그인 응답은 토큰과 함께 만료 시각(`expiresAt`, 토큰의 `exp`)을 준다. `jti`는 UUID v4다 (F001 §6).
- **`user-service`는 서명만 한다.** 의존성은 `spring-security-oauth2-jose` 하나다 (Nimbus JOSE와 비밀번호 해시의 `spring-security-crypto`가 따라온다). `spring-boot-starter-security`를 넣지 않는다. 서비스에 보안 필터 체인이 없고 토큰을 검증하지 않는다.
- **비밀번호 해시는 BCrypt(strength 10)다** (F001 §5.1).
- **아웃바운드 포트의 접미사에 `Security`를 더한다.** 비밀번호 해시와 토큰 서명의 포트는 `application/port/outbound/security/`에 `<이름>SecurityPort`로 두고(`PasswordSecurityPort`: 해시 만들기 · 맞는지 보기, `TokenSecurityPort`: 토큰 발급) 어댑터는 `infrastructure/adapter/outbound/security/`다. DB `Persistence` · Kafka `Message` · Redis `Cache` · HTTP `Client` · 오브젝트 저장소 `Storage`(ADR-0013)에 이은 여섯 번째다. domain과 application은 해시 · 서명 라이브러리를 import하지 않는다.
- gateway는 서명 · `iss` · `exp`(허용 오차 30초)를 검증하고 `X-User-Id = sub`를 넣는다. 클라이언트가 보낸 `X-User-*`는 항상 지운다.
- 인증 없이 통과하는 API 경로는 `POST /api/auth/signup` · `POST /api/auth/login` · `GET /api/products/**` · `GET /api/categories`뿐이다 (F001 §6의 인증 "없음"). gateway 자신의 `/actuator/health` · `/actuator/prometheus`도 인증 없이 열고, 밖에서는 nginx가 막는다 (ADR-0009). `/api/admin/**`은 권한 `SCOPE_ADMIN`(Spring Security가 `scope` 클레임에서 만든다)이 있어야 통과한다.
- 서비스는 역할을 다시 검사하지 않는다. 관리자 경로는 gateway가 막는다.

## 대안
- **HS256(공유 비밀)**: 검증하는 쪽도 서명할 수 있는 키를 갖는다.
- **역할을 헤더(`X-User-Role`)로 넘겨 서비스가 검사한다**: 서비스마다 같은 검사가 생긴다. 지금은 관리자 경로가 접두사 하나로 모여 있어 gateway 한 곳이면 된다.
- **JWKS 엔드포인트**: 키 교체가 쉽지만 gateway 기동이 `user-service`에 기댄다.

## 결과
- 토큰을 즉시 폐기할 수 없다. 역할이 바뀌어도 토큰 만료(최대 30분)까지는 옛 역할이다.
- 키를 바꾸면 발급한 토큰이 모두 무효가 된다.
- 비밀번호 규칙(8~72자)은 글자 수이고 BCrypt는 입력의 앞 72바이트까지만 쓴다. ASCII가 아닌 글자가 섞인 비밀번호는 72자 안에서도 72바이트를 넘을 수 있다 (F001 §5.1).
- 해시는 요청마다 CPU를 오래 쓴다. 어댑터가 이벤트 루프 밖에서 돌리고 핸들러는 트랜잭션 밖에서 부른다.
- 서비스 안에서 관리자 여부가 필요해지면(예: 관리자가 남의 주문을 본다) 그때 헤더로 넘기는 것을 새로 정한다.
