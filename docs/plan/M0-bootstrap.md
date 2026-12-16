# M0. 저장소 골격 · 부트스트랩

> 상태: DoD 충족. 남은 단계는 [M0/01](M0/01-skeleton.md) 8 · 9(로컬 확인) · 10 · 11과 [M0/02](M0/02-homeserver-deploy.md) 9~12(지표 수집 대상 · 첫 배포 확인 · compose 주석 · replica env) · 작성: 2026-12-04 · 관련: [ADR-0001](../adr/0001-inherit-trading-server-skeleton.md) · [ADR-0002](../adr/0002-discovery-and-config-server.md) · [ADR-0007](../adr/0007-flyway-container-outside-apps.md) · [ADR-0008](../adr/0008-kafka-topic-and-group-prefix.md) · [ADR-0009](../adr/0009-homeserver-deploy-registry-images.md). 선행: 없음

## 목표

**trading-server에서 골격을 승계해 빈 서비스 일곱이 뜨고, gateway 라우팅과 DB · 토픽 생성 스크립트가 동작한다. 그 사이에 F001(핵심 루프 설계)을 확정한다.**
도메인 코드는 M1부터다.

## 완료 기준 (DoD)

- [x] `build-logic` · `gradle/libs.versions.toml` · `libs/{kernel,shared,contracts}` · `platform/*`가 이식돼 빌드된다.
- [x] 로컬(`./dev up`) 또는 홈서버에서 `config-server` · `discovery-server`가 뜨고, gateway와 빈 서비스 일곱이 설정을 받아 Eureka에 등록되고 자기 DB에 붙어 기동한다 (health만). 홈서버에서 확인했다 ([M0/02](M0/02-homeserver-deploy.md) 단계 6).
- [x] 로컬 또는 홈서버에서 gateway가 `lb://<svc>-service`로 각 서비스에 라우팅하고, 토큰 없는 요청은 공개 경로(M0에서는 `POST /api/auth/signup` · `POST /api/auth/login` · `GET /api/products/**`)만 통과시킨다(그 밖은 401). 홈서버에서 확인했다 ([M0/02](M0/02-homeserver-deploy.md) 단계 6). 토큰으로 `X-User-Id`를 넣고 `/api/admin/**`을 `ADMIN`만 통과시키는 확인은 토큰 발급이 생기는 M1-02로 넘어갔다.
- [x] `docs/design/F001` · ADR-0003이 Accepted다.
- [x] 배포 방식을 정한다: 홈서버 compose, 이미지는 Gitea 레지스트리에 push하고 VERSION 태그로 pull, 공개 주소 `sub.gijun.net` → gateway `127.0.0.1:19601`, Jenkins 잡 `commerce-server` ([ADR-0009](../adr/0009-homeserver-deploy-registry-images.md)). 이미지는 그 뒤 홈서버에서 빌드하고 레지스트리를 쓰지 않게 바뀌었다 ([ADR-0017](../adr/0017-build-on-homeserver-without-registry.md)). 그 뒤 같은 호스트 포트를 콘솔 컨테이너가 받고 gateway는 그 뒤로 갔다 ([M4-07](M4/07-deploy.md)). 공유 Kafka에서 겹치지 않게 토픽 · 그룹에 접두사를 붙인다 ([ADR-0008](../adr/0008-kafka-topic-and-group-prefix.md)). 실제 배포 진행은 [M0/02](M0/02-homeserver-deploy.md).

## 단계 파일

| # | 파일 | 내용 | 선행 |
|---|---|---|---|
| 01 | [M0/01-skeleton.md](M0/01-skeleton.md) | 골격 이식, 빈 서비스, gateway, DB · 토픽 스크립트, 로컬 기동 확인, 로컬 Postgres 18 | 없음 |
| 02 | [M0/02-homeserver-deploy.md](M0/02-homeserver-deploy.md) | 홈서버 배포: 토픽 · 그룹 접두사, DB, compose, Gitea 레지스트리, Jenkins, sub.gijun.net | 01 |

## 먼저 정할 설계 (코드보다 문서)

남은 것이 없다. F001 · ADR-0003은 `Accepted`다.

## M0에서 하지 않는 것

- 상품 · 재고 · 주문 · 결제 · 배송의 도메인 코드 — M1부터
- 콘솔(프런트엔드) — M4
