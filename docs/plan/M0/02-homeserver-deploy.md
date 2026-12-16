# M0-02. 홈서버 배포 (compose · Gitea 레지스트리 · Jenkins)

> 근거: [ADR-0008](../../adr/0008-kafka-topic-and-group-prefix.md) · [ADR-0009](../../adr/0009-homeserver-deploy-registry-images.md) · [ADR-0017](../../adr/0017-build-on-homeserver-without-registry.md) · [ADR-0010](../../adr/0010-read-replica-for-query-api.md). 쓰는 법: [deploy/README.md](../../../deploy/README.md).
> 끝나면: `https://sub.gijun.net` 뒤에서 gateway와 빈 서비스 일곱이 홈서버에 떠 있고, Jenkins 잡 `commerce-server`로 다시 배포할 수 있다.

## 단계

- [x] 1. ADR-0008(토픽 `commerce.` · 그룹 `commerce-` 접두사), F001 §7, `CLAUDE.md` (Claude)
- [x] 2. `CommerceTopics` · `infra/kafka/topics.txt` · 테스트, `config-repo/<svc>-service.yml` group-id 기본값 (Claude)
- [x] 3. ADR-0009, `Dockerfile` · `.dockerignore` · `Jenkinsfile` · `deploy/{deploy.sh, deploy-test.sh, docker-compose.yml, .env.example, README.md, nginx/sub.gijun.net.conf}` (Claude)
- [x] 4. `./gradlew build` · `bash deploy/deploy-test.sh` 통과 (Claude)
- [x] 5. 홈서버: `infra-postgres`에 database 7개 + `commerce_app`, 마이그레이션 V1, `infra-kafka`에 토픽 22개, env 파일 `~/deploy-src/commerce.env` (Claude)
- [x] 6. 홈서버 기동 확인 (Claude, 커밋 `15be300`): `~/deploy-src/commerce-server`에서 `deploy.sh`와 같은 명령으로 jar(Gradle 3분) · 이미지 9개를 만들고 플랫폼 → 나머지 순으로 띄웠다. Eureka 등록 8(gateway + 서비스 7), 서비스 health UP 7, gateway `GET /api/orders` → 401, `GET /api/products` → catalog-service의 404 envelope, gateway `/actuator/prometheus` 응답
- [x] 6a. 레지스트리 push · pull 경로 확인: 토큰이 아직 없어 6은 push · pull을 빼고 로컬 이미지로 띄웠다. 그 뒤 Jenkins 잡이 VERSION 태그로 push · pull해 띄우는 것을 봤다 ([M5-10](../M5/10-verify.md) "홈서버 적용"의 Jenkins #12 · #13). `SERVICE=all`로 돌린 기록은 없다
- [x] 7. 사용자: Gitea 토큰 → Jenkins credential `commerce-registry` · Secret file `commerce-server-env` · 잡 `commerce-server`, 홈서버 `docker login git.gijun.net` (잡이 돌고 있다. 6a와 같은 기록)
- [x] 8. 사용자: nginx `sub.gijun.net` → `127.0.0.1:19601` 반영 (공개 주소가 이 포트로 온다. 받는 컨테이너는 gateway에서 콘솔로 바뀌었다, [M4-07](../M4/07-deploy.md) 기록)
- [ ] 9. lab-server: Alloy scrape 대상 11개 (lab-server 저장소. `display-service`가 더해져 10개에서 늘었다. 등록됐는지는 이 저장소에서 확인하지 못했다)
- [ ] 10. Jenkins `SERVICE=changed`로 한 번 돌려 본다. (`TAG` 롤백은 없어졌다, 단계 13)
- [ ] 11. `deploy/docker-compose.yml` 머리 주석의 "Spring 앱 9개"를 11개(플랫폼 3 + 서비스 8)로 고친다
- [ ] 12. 홈서버 env 파일(`~/deploy-src/commerce.env`)과 Jenkins Secret file `commerce-server-env`에 `<SVC>_DB_READ` 일곱이 들어 있는지 확인한다. 없으면 조회 API가 primary를 읽는다 (ADR-0010). 여덟 번째인 `DISPLAY_DB_READ`는 두 곳에 넣었다 ([M5-10](../M5/10-verify.md) "홈서버 적용")
- [x] 13. 홈서버에서 빌드하고 레지스트리를 쓰지 않게 바꾼다: ADR-0017, `Jenkinsfile` · `deploy/` · `Dockerfile` (Claude)
- [ ] 14. 13 뒤의 첫 Jenkins 배포를 확인한다: 모든 모듈의 이미지 이름이 `commerce-<module>`로 바뀐다. 이 저장소에서는 이미지 빌드를 돌려 보지 못했다

## 확인 기준

- `docker ps`에 `commerce-*` 10개가 이미지 `commerce-<module>`로 떠 있다 (단계 13 전에는 `git.gijun.net/gijunpark/commerce-<module>:<VERSION>`).
- Eureka(`commerce-discovery-server:19602`)에 gateway · 서비스 8개가 등록돼 있다.
- `curl -i http://127.0.0.1:19601/api/orders` → 401.

## 기록

- 단계 3 뒤에 이미지 태그를 커밋 해시에서 루트 `VERSION`으로 바꿨다 (PR #4, ADR-0009). 그 전에 push한 이미지만 해시 태그다.
- 단계에 없던 일: 조회 API를 읽기 replica로 보냈다 (ADR-0010, PR #14 · #15 · #16). compose와 `deploy/.env.example`에 `<SVC>_DB_READ` 일곱이 생겼다. 비워 두면 primary를 읽는다. 홈서버 env 파일에 넣었는지는 확인하지 못했다 (단계 12).
- 단계에 없던 일: jar를 이미지 빌드 안에서 만들고 buildx 빌더(env `COMMERCE_BUILDER`)가 있으면 빌드 서버에서 빌드하게 바꿨다 (ADR-0014). 단계 6의 "jar(Gradle 3분)"은 그 전의 방식이다. 홈서버에서 빌더로 시험 빌드만 했고(시험용 이미지 이름 `commerce-build-test`), Jenkins 잡으로 끝까지 도는 것은 단계 6a · 10에서 같이 확인한다.
- 단계 6의 "이미지 9개"는 그때 적은 수다. compose의 Spring 앱은 10개(플랫폼 3 + 서비스 7)다.
- 위의 수(database 7개, `commerce-*` 10개, Eureka의 gateway · 서비스 8개)는 서비스가 일곱이던 때의 것이다. `display-service`(M5)가 더해져 지금은 database 8개 · Spring 앱 11개 · 콘솔 1개다. 토픽은 그대로 22개다 (`display`는 토픽을 만들지 않는다).
- 단계 6의 확인으로 M0 DoD 2 · 3을 닫았다. 로컬 `./dev up` 확인은 [M0/01](01-skeleton.md) 단계 8 · 9에 남아 있다.
- 2026-12-14에 AWS 빌드 서버를 없앴다. 빌드를 홈서버로 되돌리면서 레지스트리 push · pull, 파라미터 `TAG` · `LOCAL_BUILD`, env `COMMERCE_BUILDER`를 걷어냈다 (단계 13, ADR-0017). 위의 6a · 7과 빌더 기록은 그 전의 방식이다.
