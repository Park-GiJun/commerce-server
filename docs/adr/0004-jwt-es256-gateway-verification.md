# ADR-0004. 접근 토큰은 user-service가 ES256으로 서명하고 gateway가 공개키로 검증한다

- 상태: Accepted · 2026-12-04
- 관련: [F001 §4 · §5.1 · §6](../design/F001-core-commerce-loop.md), [ADR-0006](0006-api-version-by-header.md), `CLAUDE.md` "인증 (gateway)"

## 맥락
- 토큰 발급은 `user-service`, 검증은 gateway 한 곳이다. 두 프로세스가 서명 키를 어떻게 나눌지 정해야 한다.
- 관리자 경로(`/api/admin/**`)가 있어 역할을 토큰에 담아야 한다.
- 시크릿은 env로만 받고 fallback을 두지 않는다.

## 결정
- **서명은 ES256(ECDSA P-256)이다.** 개인키는 `user-service`만 env `JWT_PRIVATE_KEY`(PKCS#8 PEM)로, gateway는 공개키를 env `JWT_PUBLIC_KEY`(X.509 PEM)로 갖는다.
- **gateway는 런타임에 `user-service`를 부르지 않는다.** JWKS 엔드포인트를 두지 않는다.
- 클레임: `iss = commerce-user`, `sub = userId`, `scope`(`USER` 또는 `USER ADMIN`, 공백으로 나눈다), `iat`, `exp`, `jti`.
- **접근 토큰 수명은 30분**, 갱신 토큰은 두지 않는다.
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
- 서비스 안에서 관리자 여부가 필요해지면(예: 관리자가 남의 주문을 본다) 그때 헤더로 넘기는 것을 새로 정한다.
