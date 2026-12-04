# M0-02. 홈서버 배포 (compose · Gitea 레지스트리 · Jenkins)

> 근거: [ADR-0008](../../adr/0008-kafka-topic-and-group-prefix.md) · [ADR-0009](../../adr/0009-homeserver-deploy-registry-images.md). 쓰는 법: [deploy/README.md](../../../deploy/README.md).
> 끝나면: `https://sub.gijun.net` 뒤에서 gateway와 빈 서비스 일곱이 홈서버에 떠 있고, Jenkins 잡 `commerce-server`로 다시 배포 · 롤백할 수 있다.

## 단계

- [x] 1. ADR-0008(토픽 `commerce.` · 그룹 `commerce-` 접두사), F001 §7, `CLAUDE.md` (Claude)
- [x] 2. `CommerceTopics` · `infra/kafka/topics.txt` · 테스트, `config-repo/<svc>.yml` group-id 기본값 (Claude)
- [x] 3. ADR-0009, `Dockerfile` · `.dockerignore` · `Jenkinsfile` · `deploy/{deploy.sh, deploy-test.sh, docker-compose.yml, .env.example, README.md, nginx/sub.gijun.net.conf}` (Claude)
- [x] 4. `./gradlew build` · `bash deploy/deploy-test.sh` 통과 (Claude)
- [ ] 5. 홈서버: `infra-postgres`에 database 7개 + `commerce_app`, 마이그레이션 V1, `infra-kafka`에 토픽 22개, env 파일 `~/deploy-src/commerce.env` (Claude)
- [ ] 6. 홈서버 수동 배포 `all`: 이미지 push · pull, Eureka 등록 9, health, gateway 경유 토큰 없는 `GET /api/orders` → 401 (Claude)
- [ ] 7. 사용자: Gitea 토큰 → Jenkins credential `commerce-registry` · Secret file `commerce-server-env` · 잡 `commerce-server`, 홈서버 `docker login git.gijun.net`
- [ ] 8. 사용자: nginx `sub.gijun.net` → `127.0.0.1:19601` 반영
- [ ] 9. lab-server: Alloy scrape 대상 9개 (lab-server 저장소)
- [ ] 10. Jenkins `SERVICE=changed`로 한 번, `TAG=<해시>`로 롤백 한 번 돌려 본다

## 확인 기준

- `docker ps`에 `commerce-*` 9개가 `git.gijun.net/gijunpark/commerce-<module>:<해시>`로 떠 있다.
- Eureka(`commerce-discovery-server:19602`)에 gateway · 서비스 8개가 등록돼 있다.
- `curl -i http://127.0.0.1:19601/api/orders` → 401.
