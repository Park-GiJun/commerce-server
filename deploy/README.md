# 배포

홈서버에 compose 프로젝트 `commerce`로 올린다. 이미지는 `git.gijun.net/gijunpark/commerce-<module>`에 루트 `VERSION`(예: `0.1.3`)과 `latest`로 push하고, 배포는 **VERSION 태그로 pull**해 띄운다. Jenkins 잡 `commerce-server`와 수동 배포가 모두 `deploy/deploy.sh`를 쓴다. jar와 이미지는 `docker buildx`로 빌드하고, 빌더가 주어지면 빌드 서버에서 빌드한다. 왜 이렇게 하는지는 [ADR-0009](../docs/adr/0009-homeserver-deploy-registry-images.md) · [ADR-0014](../docs/adr/0014-image-build-on-build-server.md).

| 무엇 | 값 |
|---|---|
| 대상 (compose 서비스 = 모듈) | `config-server` · `discovery-server` · `api-gateway` · `user-service` · `catalog-service` · `inventory-service` · `cart-service` · `order-service` · `payment-service` · `shipping-service` · `display-service` |
| 컨테이너 | `commerce-<module>` |
| 망 | `commerce-net`(내부), external `infra-net`(Postgres · Kafka), external `lab-otlp`(trace · 지표) |
| 호스트 포트 | 콘솔만 `127.0.0.1:19601` → 컨테이너 80. gateway는 호스트에 열지 않는다 |
| 공개 주소 | `https://sub.gijun.net` → 호스트 nginx([nginx/sub.gijun.net.conf](nginx/sub.gijun.net.conf), 통째로 넘긴다) → 콘솔 `127.0.0.1:19601`. 콘솔의 nginx([client/web/nginx.conf](../client/web/nginx.conf))가 `/api/**`는 gateway(`commerce-api-gateway:19600`)로, `/images/**`는 상품 이미지 저장소(`infra-garage:3902`)로 넘기고 나머지는 콘솔 화면이다 |
| 이미지 | `git.gijun.net/gijunpark/commerce-<module>:<VERSION>` (+ `:latest`). 라벨 `org.opencontainers.image.version` · `org.opencontainers.image.revision`(커밋) |
| env | Jenkins Secret file `commerce-server-env` / 수동은 `~/deploy-src/commerce.env`. 키는 [.env.example](.env.example) |
| 레지스트리 인증 | Jenkins credential `commerce-registry` (Username with password) / 수동은 홈서버 계정의 `docker login git.gijun.net` |
| 빌드하는 곳 | env `COMMERCE_BUILDER`의 buildx 빌더(빌드 서버). 비면 `deploy.sh`를 돌리는 호스트 |

## 쓰는 법

```
bash deploy/deploy.sh --env-file <env 파일> [대상]                 # 빌드 · push · 배포
bash deploy/deploy.sh --env-file <env 파일> --tag <VERSION> <대상> # 롤백 (빌드 없이 그 태그를 pull)
```

| 대상 | 뜻 |
|---|---|
| `console` | 콘솔만. 쉼표 목록에 섞어 쓴다 (`catalog-service,console`) |
| `changed` (기본) | `DEPLOYED_COMMIT`부터 HEAD까지 바뀐 파일로 고른다. 성공하면 `DEPLOYED_COMMIT`을 HEAD로 바꾼다. 기준이 없으면 전부 배포한다 |
| `all` | 백엔드 11개 · 콘솔 · 토픽 전부. (`--tag`의 `all`은 백엔드 11개다. 콘솔은 이름으로 고른다) 성공하면 `DEPLOYED_COMMIT`을 HEAD로 바꾼다. 처음 배포는 이것으로 한다 |
| 쉼표 목록 | 예: `order-service,api-gateway`. 이름은 위의 모듈과 `topics`. `DEPLOYED_COMMIT`은 그대로 둔다 |

| 옵션 | 뜻 |
|---|---|
| `--env-file PATH` | compose env 파일. 없으면 env `ENV_FILE` |
| `--tag VERSION` | 롤백. 빌드 · push · 토픽 없이 그 태그를 pull해 띄운다. VERSION 전에 올린 이미지는 커밋 해시(7~40자)로 준다. 대상은 쉼표 목록이나 `all`. `latest`는 받지 않는다. `DEPLOYED_COMMIT`은 그대로 둔다 |
| `--base COMMIT` | `changed`의 기준을 이 커밋으로 바꾼다 |
| `--dry-run` | 고른 대상과 실행할 명령만 출력한다 |
| `--files-from PATH` | git diff 대신 이 파일의 경로 목록으로 고른다 (`--dry-run`과 함께, 매핑 확인용) |

| env | 기본값 | 뜻 |
|---|---|---|
| `REGISTRY_PREFIX` | `git.gijun.net/gijunpark` | 이미지 이름 앞부분 |
| `DEPLOYED_COMMIT_FILE` | checkout 루트의 `DEPLOYED_COMMIT` | 지난 배포 커밋을 적는 파일 (미추적) |
| `COMMERCE_BUILDER` | (없음) | 이미지를 빌드할 buildx 빌더 이름. 비면 이 호스트의 기본 빌더로 빌드한다 |
| `COMMERCE_BUILDER_ENDPOINT` | (없음) | 그 이름의 빌더가 없을 때 만들 docker 엔드포인트 (예: `ssh://<빌드 서버 별칭>`). 빌더가 이미 있으면 쓰지 않는다 |
| `GRADLE_WORKERS` | `2` | `org.gradle.workers.max` (build-arg) |
| `CONSOLE_BACKEND_DEFAULT` | `mixed` | 콘솔 이미지의 기본 백엔드 모드 (`demo` · `gateway` · `mixed`, [client/README.md](../client/README.md)) |

## 하는 일 (순서)

1. **토픽**: 대상에 토픽이 있으면 `infra/kafka/create-topics.sh` (`infra-kafka` 컨테이너 안의 CLI).
2. **레지스트리 확인**: 빌드 대상마다 `:<VERSION>`이 레지스트리에 있는지 본다. 없으면 빌드한다. 있고 revision 라벨이 HEAD면 그 모듈은 빌드하지 않고 있는 이미지를 쓴다(같은 커밋 재시도). 다른 커밋이면 덮어쓰지 않고 멈춘다. VERSION을 올린 커밋으로 다시 배포한다.
3. **빌더**: `COMMERCE_BUILDER`가 있으면 그 빌더에 닿는지 본다(`docker buildx inspect --bootstrap`). 그 이름의 빌더가 없으면 `COMMERCE_BUILDER_ENDPOINT`로 만든다. 닿지 않으면 멈춘다. 비어 있으면 이 호스트의 기본 빌더를 쓴다.
4. **이미지 · push**: `git archive HEAD`를 임시 폴더에 풀어 컨텍스트로 쓴다(커밋하지 않은 변경은 들어가지 않는다). 대상마다 하나씩 `docker buildx build --push`(루트 `Dockerfile`)로 `:<VERSION>` · `:latest`를 빌드해 올린다. Dockerfile의 `build` 단계가 빌드 대상의 `:bootJar`를 Gradle 한 번으로 만들고, 첫 이미지 뒤의 모듈은 그 레이어를 캐시로 쓴다. Gradle 사용자 홈은 빌더의 캐시 마운트(`commerce-gradle`)다.
5. **태그 정하기**: 대상은 새 태그(빌드면 HEAD의 `VERSION`, 롤백이면 `--tag`), 대상이 아닌 모듈은 지금 떠 있는 컨테이너의 태그. 로그의 `deploy.tags <module>=<태그>` 줄이 이번 배포 뒤의 전체 상태다. 이 값과 `IMAGE_PREFIX`를 임시 env 파일로 compose에 넘긴다.
6. **pull**: 대상만 `docker compose pull`.
7. **기동**: `config-server` · `discovery-server`가 대상이거나 설정 재기동 · compose 변경이 있으면 먼저 `up -d --wait`. 그다음 나머지 대상을 `up -d --no-deps`. `deploy/docker-compose.yml`이 바뀌었으면 떠 있는 모듈 전부에 `up -d`를 걸어 compose가 정의가 바뀐 것만 다시 만들게 한다.
8. **재기동**: 설정(`config-repo/<svc>.yml`)만 바뀐 서비스는 `restart`한다 (기동 때 Config Server에서 설정을 받는다).
9. **기록**: `changed` · `all`이 성공하면 `DEPLOYED_COMMIT`에 HEAD를 적는다.

## VERSION

루트 `VERSION`이 이미지 태그의 정본이다. `.githooks/pre-commit`이 커밋마다 끝자리를 1 올린다. **직접 고치지 않는다.** 큰 자리는 `VERSION_BUMP=minor git commit ...`(또는 `major`), 올리지 않으려면 `VERSION_BUMP=none`. 새로 클론하면 `git config core.hooksPath .githooks`.

- GitHub에서 머지한 커밋은 훅을 거치지 않는다. 브랜치의 마지막 커밋이 올린 값이 그대로 배포된다.
- 두 브랜치가 같이 올리면 머지할 때 `VERSION`이 충돌한다. 큰 쪽보다 하나 올린 값으로 맞춘다.
- 훅 없이 만든 커밋(웹 편집 등)은 VERSION이 그대로라 빌드할 모듈의 태그가 이미 있으면 배포가 멈춘다. VERSION을 올린 커밋을 하나 더 만든다.

## 바뀐 파일 → 대상

정본은 `deploy/deploy.sh`의 `classify`다. 매핑은 `bash deploy/deploy-test.sh`로 확인한다.

| 바뀐 경로 | 대상 |
|---|---|
| `docs/**`, `*.md` | 없음 |
| `services/<svc>/**`, `platform/<x>/**` | 그 모듈 |
| `platform/config-server/src/main/resources/config-repo/<svc>.yml` | `config-server` 빌드 + `<svc>` 재기동 |
| `.../config-repo/application.yml` | `config-server` 빌드 + gateway · 서비스 8개 재기동 |
| `libs/**`, `build-logic/**`, `gradle/**`, 루트 `*.gradle.kts`, `gradle.properties`, `gradlew`, `Dockerfile`, `.dockerignore` | 백엔드 11개 전부 |
| `client/**` (`*.md` 제외) | `console`. `git archive HEAD:client`를 컨텍스트로 `client/Dockerfile`을 같은 빌더에서 빌드한다 |
| `infra/kafka/**` | 토픽 스크립트 |
| `infra/storage/**` | 없음. `infra/storage/init.sh`를 다시 돌리라고 알린다 ([infra/storage/README.md](../infra/storage/README.md)) |
| `infra/seed/images.sh`, `client/web/src/jsMain/resources/images/**` | `infra/seed/images.sh`로 시드 그림을 다시 올리라고 알린다. 그림은 콘솔 번들에도 들어 있어 `console`도 빌드한다 |
| `infra/seed/**` (`images.sh` 제외) | 없음. 시드 데이터는 배포가 넣지 않는다 ([infra/seed/README.md](../infra/seed/README.md)) |
| `infra/db/**`, `infra/init-databases.sql` | 없음. `infra/db/migrate.sh`로 따로 적용하라고 알린다 ([infra/db/README.md](../infra/db/README.md)) |
| `dev`, `.env.dev.example`, `infra/dev/**` | 없음 (로컬 개발 환경) |
| `VERSION`, `.githooks/**` | 없음 (커밋마다 바뀐다) |
| `deploy/docker-compose.yml` | 정의가 바뀐 서비스 (compose가 판단) |
| `deploy/**` 나머지, `Jenkinsfile`, `.gitignore` 등 | 없음 |
| 그 밖 | 없음. 경고를 남긴다. 필요하면 대상을 직접 골라 다시 배포한다 |

빌드하는 서비스는 다시 만들어지며 설정을 새로 받으므로 재기동 목록에서 빠진다.

## 롤백

1. 되돌릴 태그를 고른다. 지난 배포 로그의 `deploy.tags` 줄, 또는 `docker ps --format '{{.Names}} {{.Image}}' | grep commerce-`, 또는 Gitea의 Packages(`https://git.gijun.net/gijunpark/-/packages`).
2. Jenkins `commerce-server`를 `TAG=<VERSION>`, `SERVICE=<모듈 목록 또는 all>`로 돌린다. 수동은 `bash deploy/deploy.sh --env-file ~/deploy-src/commerce.env --tag 0.1.3 order-service`.
3. 그 모듈이 그 버전으로 빌드된 적이 없으면 pull이 실패하고 아무것도 바뀌지 않는다. 모듈마다 태그가 다를 수 있으니 모듈별로 고른다.
4. 롤백은 `DEPLOYED_COMMIT`을 바꾸지 않는다. 고친 커밋을 다시 `changed`로 배포하면 롤백한 모듈이 바뀐 파일에 들지 않을 수 있으니, 그때는 그 모듈을 쉼표 목록으로 골라 배포한다.

## Jenkins

잡 `commerce-server` (Pipeline script from SCM, 이 저장소의 `Jenkinsfile`). 파라미터 `SERVICE`(기본 `changed`) · `TAG`(기본 빈 값)를 그대로 `deploy.sh`에 넘긴다.

- Secret file `commerce-server-env`: `deploy/.env.example`의 키를 모두 채운 파일. **홈서버의 env 파일과는 따로 있는 사본이다.** env 키를 더하거나 값을 바꾸면 이 Secret file과 홈서버의 env 파일(수동 배포 · `infra/db/migrate.sh` · `infra/storage/init.sh` · `infra/seed/images.sh`가 읽는다)을 둘 다 고친다. 한쪽만 고치면 Jenkins 배포나 수동 작업 가운데 하나가 값이 없어 멈춘다.
- Username with password `commerce-registry`: Gitea 사용자 `gijunpark` + `write:package` 권한 액세스 토큰. 빌드마다 작업 공간 안의 임시 `DOCKER_CONFIG`(`.docker-ci/`)에 로그인하고, 끝나면 logout · 삭제한다.
- `DEPLOYED_COMMIT`은 잡 작업 공간에 남는다. 작업 공간을 지우면 다음 `changed`는 전부 배포한다.
- 빌드 서버: Jenkins의 env(전역 속성 또는 잡)에 `COMMERCE_BUILDER`(빌더 이름) · `COMMERCE_BUILDER_ENDPOINT`(예: `ssh://<별칭>`)를 둔다. 빌드마다 임시 `DOCKER_CONFIG`로 시작하므로 `deploy.sh`가 그 이름의 빌더를 매번 만들고, 빌드 서버의 BuildKit 컨테이너와 캐시는 이름이 같으면 이어 쓴다. Jenkins 컨테이너에 buildx 플러그인과 빌드 서버로 가는 ssh 설정이 있어야 한다. `BUILDX_BUILDER`를 전역 env로 두지 않는다 (다른 잡의 `docker build`까지 빌드 서버로 간다).
- 파라미터 `LOCAL_BUILD`를 켜면 그 빌드만 `COMMERCE_BUILDER`를 지우고 홈서버에서 빌드한다. 빌드 서버가 꺼져 있거나 닿지 않을 때 쓴다.

## 수동 배포 (홈서버)

수동 배포 폴더는 git clone이다. 변경 목록을 서버가 자기 checkout에서 계산한다. 홈서버 계정이 한 번 `docker login git.gijun.net` 해 두어야 한다 (빌드까지 하려면 `write:package` 토큰).

```
cd ~/deploy-src/commerce-server
git fetch origin && git checkout --detach origin/master
bash deploy/deploy.sh --env-file ~/deploy-src/commerce.env --dry-run   # 대상 확인
COMMERCE_BUILDER=<빌더 이름> bash deploy/deploy.sh --env-file ~/deploy-src/commerce.env   # 빌드 서버에서 빌드
bash deploy/deploy.sh --env-file ~/deploy-src/commerce.env                                # 홈서버에서 빌드
```

빌더 이름은 `docker buildx ls`로 본다. 빌드 서버와 빌더의 구성은 homeserver-infra 저장소의 `build-server/README.md`다.

## 처음 한 번 (홈서버)

1. DB · 롤 · 스키마: [infra/db/README.md](../infra/db/README.md)의 "홈서버" 절.
2. 토픽: `bash infra/kafka/create-topics.sh` (`all` 배포도 한다).
3. env 파일 `~/deploy-src/commerce.env`(권한 600) → Jenkins Secret file `commerce-server-env`로 올린다.
4. 레지스트리 토큰 → Jenkins credential `commerce-registry`, 홈서버 `docker login git.gijun.net`.
5. 첫 배포는 `all`.
6. nginx: `deploy/nginx/sub.gijun.net.conf`를 `/etc/nginx/sites-available/sub.gijun.net`에 복사하고 reload (root).
7. 상품 데이터: 관리자의 등록 · 공개 API가 생기기 전까지는 `infra/seed/dev/catalog.sql`을 `commerce_catalog`에 넣는다 ([infra/seed/dev/README.md](../infra/seed/dev/README.md)). 조회만 되고 재고 · 사본은 생기지 않는다.
8. 상품 이미지 저장소: 공용 Garage(`infra-garage`, homeserver-infra)에 버킷 · 접근 키를 맞추고 시드 그림을 올린다. 순서는 [infra/storage/README.md](../infra/storage/README.md)의 "홈서버" 절 ([ADR-0013](../docs/adr/0013-product-image-upload-object-storage.md)).
9. 전시의 처음 내용: `display-service`의 상품 사본 채우기가 끝난 뒤(`commerce_display`의 `product_copy_backfill.completed_at`) `infra/seed/display.sh`로 기획전 · 배너 · 띠를 넣는다 ([infra/seed/README.md](../infra/seed/README.md)). 배너 그림은 8의 `images.sh`가 올린다.
10. 지표: lab-server 저장소의 Alloy scrape 대상에 `commerce-<module>:<포트>/actuator/prometheus` 11개를 더한다 (lab-server 소유).

## 주의

- 동시 빌드는 홈서버를 멈춘다 (trading 2026-11-28, load ~700 · swap 소진 · SSH 불통). 이미지는 하나씩 빌드한다. 홈서버에서 빌드할 때(`COMMERCE_BUILDER` 없음 · `LOCAL_BUILD`)는 Gradle이 홈서버에서 돌고 컨테이너 메모리 상한이 없다 (ADR-0014).
- 빌드 서버는 빌드할 때만 켠다. 꺼져 있으면 빌드하는 배포는 빌더 확인에서 멈추고 아무것도 바꾸지 않는다. 롤백(`--tag`)은 빌드하지 않으므로 상관없다.
- Dockerfile은 BuildKit 전용이다. buildx가 없는 Docker에서는 빌드하지 못한다.
- compose에는 `build:`가 없다. `docker compose`를 직접 부르면 `IMAGE_PREFIX` · `TAG_*`가 없어 멈춘다. 늘 `deploy/deploy.sh`로 배포한다.
- `latest`는 마지막으로 빌드한 이미지일 뿐 떠 있는 이미지가 아닐 수 있다 (롤백 뒤에는 다르다). 배포에 쓰지 않는다.
- Gitea Packages에 버전 태그가 쌓인다. Gitea 패키지 정리 규칙으로 오래된 것을 지운다. 지운 태그로는 롤백할 수 없다.
- Gradle 캐시는 빌더의 캐시 마운트(`commerce-gradle` · `commerce-client-gradle`)에 있다. 비우려면 `docker buildx prune --builder <빌더 이름>`(홈서버의 기본 빌더는 `--builder` 없이). 다음 배포가 의존성부터 다시 받는다. 예전의 볼륨 `commerce-gradle-cache`는 쓰지 않으니 지워도 된다.
