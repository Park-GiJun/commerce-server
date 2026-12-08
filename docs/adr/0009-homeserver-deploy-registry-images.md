# ADR-0009. 홈서버에 compose로 올리고, 이미지는 Gitea 레지스트리에 push한 뒤 VERSION 태그로 pull해 배포한다

- 상태: Accepted · 2026-12-04
- 관련: [ADR-0002](0002-discovery-and-config-server.md), [ADR-0004](0004-jwt-es256-gateway-verification.md), [ADR-0007](0007-flyway-container-outside-apps.md), [ADR-0008](0008-kafka-topic-and-group-prefix.md), [ADR-0010](0010-read-replica-for-query-api.md), [deploy/README.md](../../deploy/README.md), trading-server ADR-0013 · ADR-0014

## 맥락
- 학습 · 포트폴리오 프로젝트라 사람이 볼 수 있는 곳에 떠 있어야 한다. 홈서버(N100, 4코어 · RAM 32GB) 한 대에 Postgres(`infra-postgres`) · Kafka(`infra-kafka`) · Jenkins(`ci-jenkins`) · 관측(lab-server) · Gitea(`git.gijun.net`)가 이미 있다.
- trading-server(trading ADR-0013)는 홈서버에서 jar를 Gradle 한 번으로 만들고 이미지를 그 자리에서 빌드해 바로 띄웠다. 지금 어떤 이미지가 떠 있는지는 그 checkout의 `DEPLOYED_COMMIT`과 로컬 이미지에만 남고, 되돌리려면 옛 커밋을 다시 빌드해야 했다.
- `git.gijun.net`의 Gitea에 컨테이너 레지스트리(`/v2/`)가 켜져 있다. 패키지는 owner(사용자 `gijunpark`)의 Packages에 쌓인다.
- 홈서버 Docker에는 buildx가 없다 (classic builder). 이미지를 동시에 빌드하면 홈서버가 멈춘 적이 있다 (trading 2026-11-28).
- Jenkins는 컨테이너 안에서 호스트 Docker를 부른다. 작업 공간 경로가 호스트 경로와 달라 소스를 bind mount할 수 없다.

## 결정

### 어디에 · 무엇을
- **홈서버에 compose 프로젝트 `commerce`로 올린다** (`deploy/docker-compose.yml`). 대상은 Spring 앱 10개: `config-server` · `discovery-server` · `api-gateway` · 서비스 7개. 컨테이너 이름은 `commerce-<module>`, 내부 망은 `commerce-net`.
- **DB · Kafka는 공유 인프라를 쓴다.** DB 서비스 7개는 external 망 `infra-net`에 붙어 `infra-postgres:5432/commerce_<svc>`에 앱 롤 `commerce_app`으로 접속한다. Kafka는 `kafka:9092`이고 토픽 · 그룹 이름은 접두사로 가른다 (ADR-0008). database · 롤은 `infra/init-databases.sql`, 스키마는 `infra/db/migrate.sh`로 배포와 따로 적용한다 (ADR-0007).
- **호스트에 여는 포트는 콘솔 하나**, `127.0.0.1:19601`(컨테이너 안 80)이다. 공개 주소는 `sub.gijun.net`이고 호스트 nginx가 TLS를 끝내고 `127.0.0.1:19601`로 통째로 넘긴다. 저장소 사본은 `deploy/nginx/sub.gijun.net.conf`이고 적용은 사람이 한다 (root).
- **경로는 콘솔 컨테이너(`commerce-console`)의 nginx가 가른다** (`client/web/nginx.conf`). `/api/**`는 gateway(`commerce-net`의 `commerce-api-gateway:19600`)로, `/images/**`는 상품 이미지 저장소(`infra-net`의 `infra-garage:3902`, [ADR-0013](0013-product-image-upload-object-storage.md))로 넘기고 나머지는 콘솔의 정적 파일로 답한다. gateway는 호스트에 포트를 열지 않는다. gateway의 `/actuator/**`(health · prometheus, 인증 없음)는 `/api/` 밖이라 밖에서 닿지 않고, 호스트 nginx도 404로 막는다. 수집은 `lab-otlp` 망 안에서만 한다.
- **콘솔도 같은 방식의 이미지다** (`commerce-console:<VERSION>`). `deploy.sh`가 `git archive HEAD:client`를 빌드 컨텍스트로 넘겨 `client/Dockerfile`로 빌드하고(안에서 Gradle이 번들을 만든다) 레지스트리에 push한 뒤 VERSION 태그로 pull해 띄운다. 운영 콘솔의 기본 백엔드 모드는 `mixed`다: 분류 · 상품 조회는 gateway에서 읽고 나머지는 더미가 답한다 ([M4-07](../plan/M4/07-deploy.md)). 백엔드의 API가 늘면 gateway 구현으로 옮기고 마지막에 기본값을 `gateway`로 바꾼다.
- **관측은 lab-server가 소유한다.** 10개 모두 external 망 `lab-otlp`에 붙는다. trace는 `http://lab-alloy:4318/v1/traces`(OTLP), 지표는 lab-server Alloy가 `commerce-<module>:<포트>/actuator/prometheus`를 긁는다(pull, trading ADR-0014와 같다). 대상 목록은 lab-server 저장소가 갖는다. 로그는 stdout JSON(logstash 형식).
- 시크릿(`DB_*` · `<SVC>_DB` · `JWT_PRIVATE_KEY` · `JWT_PUBLIC_KEY`)은 env 파일 하나로 받는다. Jenkins Secret file `commerce-server-env`, 수동 배포는 홈서버의 `~/deploy-src/commerce.env`(저장소 밖, 권한 600). 키 목록은 `deploy/.env.example`. compose는 fallback 없이 `:?`로 받는다.

### 빌드 → push
- **jar는 이미지 밖에서 Gradle 한 번으로 만든다** (trading ADR-0013과 같다). `eclipse-temurin:25-jdk` 컨테이너에 `git archive HEAD`를 `docker cp`로 넣고, 필요한 모듈의 `:bootJar`를 한 번에 돌린 뒤 `deploy/jars/<module>.jar`로 꺼낸다. Gradle 사용자 홈은 named volume `commerce-gradle-cache`다. 커밋한 것만 들어간다.
- **이미지는 루트 `Dockerfile` 하나**(`eclipse-temurin:25-jre` + jar)로 모듈마다 `docker build`를 **하나씩** 한다. compose에는 `build:`를 두지 않는다.
- **이미지 이름은 `git.gijun.net/gijunpark/commerce-<module>`이고, 태그는 HEAD의 루트 `VERSION`(semver `x.y.z`)과 `latest` 둘이다.** 둘 다 push한다. 이미지에는 라벨 `org.opencontainers.image.version`(VERSION) · `org.opencontainers.image.revision`(커밋 전체 해시)을 붙인다.
  - `VERSION`은 lab-server와 같은 방식으로 `.githooks/pre-commit`이 커밋마다 끝자리를 1 올린다(`VERSION_BUMP=minor|major|none`). 그래서 커밋마다 태그가 다르다.
  - **같은 태그를 덮어쓰지 않는다.** 빌드 전에 모듈마다 레지스트리에 그 태그가 있는지 본다(`docker manifest inspect`). 있고 revision 라벨이 HEAD와 같으면 같은 커밋의 재시도이므로 그 모듈은 빌드하지 않고 있는 이미지를 쓴다. 다른 커밋이면 배포를 멈춘다 (훅을 거치지 않은 커밋 · 버전을 손으로 되돌린 경우).
- **바뀐 모듈만 빌드 · push한다.** 지난 배포 커밋(`DEPLOYED_COMMIT`)과 HEAD의 차이로 고른다. 경로 → 대상 매핑의 정본은 `deploy/deploy.sh`의 `classify`이고 `deploy/deploy-test.sh`가 확인한다.

### pull → 기동
- **배포는 VERSION 태그로 한다.** compose의 `image:`는 `${IMAGE_PREFIX}/commerce-<module>:${TAG_<MODULE>}`이고, `deploy.sh`가 모듈마다 태그를 정해 생성 env 파일로 compose에 넘긴다. `latest`는 사람이 손으로 받아 볼 때의 편의일 뿐 배포에 쓰지 않는다.
  - 이번 대상은 새 태그(빌드했으면 HEAD의 VERSION, 롤백이면 지정한 태그), 대상이 아닌 모듈은 **지금 떠 있는 컨테이너의 태그**를 그대로 쓴다. 상태 파일이 아니라 실제 컨테이너가 기준이라 Jenkins와 수동 배포가 섞여도 다른 모듈을 옛 태그로 되돌리지 않는다.
- 대상만 `docker compose pull` 한 뒤, 플랫폼(`config-server` · `discovery-server`)을 `up -d --wait`로 먼저 올리고 나머지 대상을 `up -d` 한다. `config-repo/<svc>-service.yml`만 바뀐 서비스는 config-server를 새로 올린 뒤 `restart` 한다.
- **롤백은 태그를 지정해 다시 배포하는 것이다.** `deploy.sh --tag <VERSION> <대상>`(Jenkins 파라미터 `TAG`)는 빌드하지 않고 그 태그를 pull해 띄운다. VERSION을 도입하기 전에 push한 이미지는 커밋 해시 태그라 `--tag`가 해시(7~40자)도 받는다. 대상은 쉼표 목록이나 `all`이고 `changed`와 함께 쓰지 않는다. 그 모듈이 그 버전으로 빌드된 적이 없으면 pull이 실패하고 아무것도 바꾸지 않는다. 롤백은 `DEPLOYED_COMMIT`을 바꾸지 않는다.

### 인증
- push · pull 모두 Gitea 사용자 `gijunpark`의 액세스 토큰으로 `docker login git.gijun.net` 한다. Jenkins는 credential `commerce-registry`(Username with password, `write:package`)로 빌드마다 작업 공간 안의 임시 `DOCKER_CONFIG`에 로그인하고 끝나면 지운다. 수동 배포는 홈서버 계정이 한 번 `docker login git.gijun.net` 해 둔다 (`read:package`면 롤백만, `write:package`면 빌드도).

## 대안
- **trading 방식 그대로 (홈서버에서 빌드해 바로 띄운다, 레지스트리 없음)**: 가장 단순하고 이미 검증됐다. 대신 무엇이 떠 있는지가 서버 로컬 이미지에만 있고, 롤백은 옛 커밋을 다시 빌드하는 일이라 몇 분 걸리며 빌드가 깨져 있으면 되돌릴 수도 없다.
- **커밋 짧은 해시를 태그로 쓴다**: 따로 관리할 파일이 없고 태그가 커밋과 1:1이다. 대신 대시보드 · `docker ps`에서 `commerce-order-service:37c15e1`처럼 읽혀 무엇이 앞선 것인지 알 수 없고, 롤백할 태그를 고르기도 어렵다. 커밋은 revision 라벨로 남기므로 해시 태그 없이도 찾을 수 있다.
- **`latest`로 배포한다**: compose 파일이 단순해진다. 대신 같은 compose가 시점마다 다른 이미지를 띄우고, 일부만 빌드한 뒤 다른 모듈이 다시 뜨면 의도하지 않은 이미지를 받는다. 무엇이 떠 있는지 태그로 알 수 없다.
- **모든 모듈을 매번 같은 태그로 빌드 · push한다**: 태그가 하나라 롤백이 "그 커밋 전부"로 단순해진다. 대신 한 줄 고쳐도 10개를 빌드 · push하고, Gradle 한 번은 줄어도 이미지 10개 · 레이어 업로드가 매번 든다. 지금은 모듈별 태그를 컨테이너에서 읽는 것으로 충분하다.
- **CI가 따로 빌드하고(GitHub Actions 등) 홈서버는 받기만 한다**: 홈서버 부하가 준다. 대신 레지스트리가 홈서버 안에 있어 밖의 러너가 push하려면 레지스트리를 공개 쓰기로 열어야 하고, JDK 25 · 캐시를 러너에서 다시 맞춰야 한다.
- **BuildKit 캐시 마운트로 Dockerfile 안에서 빌드한다**: buildx가 없어 쓸 수 없다 (trading ADR-0013).
- **이 저장소 전용 Postgres · Kafka를 띄운다**: 격리는 좋다. 대신 홈서버 자원을 더 쓰고 lab-server의 exporter · 대시보드가 보지 못한다.

## 결과
- 무엇이 떠 있는지는 `docker ps`의 이미지 태그(VERSION)로 알고, 그 커밋은 이미지의 revision 라벨로 안다. 롤백은 빌드 없이 pull 한 번이라 몇 초다.
- 모듈마다 태그가 다를 수 있다. 한 버전에서 빌드되지 않은 모듈은 그 버전 태그가 없다. "그 버전의 전부"로 되돌리려면 모듈마다 그때 떠 있던 태그를 고른다(배포 로그의 `deploy.tags` 줄).
- Gitea Packages에 태그가 계속 쌓인다. 디스크를 보고 Gitea의 패키지 정리 규칙(cleanup rule)으로 오래된 태그를 지운다. 지운 태그로는 롤백할 수 없다.
- 레지스트리가 홈서버 안(`lab-gitea-1`)에 있어 Gitea가 죽으면 새 배포 · 롤백이 멈춘다. 떠 있는 컨테이너는 영향이 없다.
- 백엔드는 늘 `deploy/deploy.sh`로 배포한다. compose를 직접 부르면 태그 env가 없어 멈춘다 (의도한 것이다).
- 두 브랜치가 같이 `VERSION`을 올리면 머지할 때 그 줄이 충돌한다. 큰 쪽보다 하나 올린 값으로 맞춘다.
- `VERSION`만 바뀐 커밋은 배포 대상을 만들지 않는다. 빌드하지 않은 모듈은 옛 버전 태그로 계속 떠 있다.
- `DEPLOYED_COMMIT`은 checkout마다 따로 있다. 다른 경로로 배포한 뒤에는 더 많이 다시 빌드할 뿐 덜 빌드하지 않는다.
- trading-server와 다른 점: 이미지를 레지스트리에 push하고 VERSION 태그로 pull한다, compose에 `build:`가 없다, 롤백이 `--tag`로 된다, 콘솔이 공개 주소의 진입점이고 gateway를 그 뒤에 둔다, 이름 · 포트 · 망이 `commerce`다.

## 되돌리는 조건
- 레지스트리를 홈서버 밖으로 옮길 때 (빌드를 CI로 옮길지 다시 본다)
- 홈서버 Docker에 buildx가 들어와 캐시 마운트를 쓸 수 있을 때
