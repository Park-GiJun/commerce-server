# 배포

홈서버에 compose 프로젝트 `commerce`로 올린다. Jenkins 잡 `commerce-server`와 수동 배포가 모두 `deploy/deploy.sh`를 쓴다. jar와 이미지는 홈서버에서 `docker compose build`로 하나씩 만들고 `docker compose up -d`로 띄운다. 레지스트리에 올리지 않는다. 왜 이렇게 하는지는 [ADR-0009](../docs/adr/0009-homeserver-deploy-registry-images.md) · [ADR-0017](../docs/adr/0017-build-on-homeserver-without-registry.md).

| 무엇 | 값 |
|---|---|
| 대상 (compose 서비스 = 모듈) | `config-server` · `discovery-server` · `api-gateway` · `user-service` · `catalog-service` · `inventory-service` · `cart-service` · `order-service` · `payment-service` · `shipping-service` · `display-service` |
| 컨테이너 | `commerce-<module>` |
| 망 | `commerce-net`(내부), external `infra-net`(Postgres · Kafka), external `lab-otlp`(trace · 지표) |
| 호스트 포트 | 콘솔만 `127.0.0.1:19601` → 컨테이너 80. gateway는 호스트에 열지 않는다 |
| 공개 주소 | `https://sub.gijun.net` → 호스트 nginx([nginx/sub.gijun.net.conf](nginx/sub.gijun.net.conf), 통째로 넘긴다) → 콘솔 `127.0.0.1:19601`. 콘솔의 nginx([client/web/nginx.conf](../client/web/nginx.conf))가 `/api/**`는 gateway(`commerce-api-gateway:19600`)로, `/images/**`는 상품 이미지 저장소(`infra-garage:3902`)로 넘기고 나머지는 콘솔 화면이다 |
| 이미지 | `commerce-<module>` (홈서버에만 있다). 라벨 `org.opencontainers.image.version`(루트 `VERSION`) · `org.opencontainers.image.revision`(커밋) |
| env | Jenkins Secret file `commerce-server-env` / 수동은 `~/deploy-src/commerce.env`. 키는 [.env.example](.env.example) |
| 빌드하는 곳 | `deploy.sh`를 돌리는 호스트(홈서버) |

## 쓰는 법

```
bash deploy/deploy.sh --env-file <env 파일> [대상]   # 빌드 · 배포
```

| 대상 | 뜻 |
|---|---|
| `console` | 콘솔만. 쉼표 목록에 섞어 쓴다 (`catalog-service,console`) |
| `changed` (기본) | `DEPLOYED_COMMIT`부터 HEAD까지 바뀐 파일로 고른다. 성공하면 `DEPLOYED_COMMIT`을 HEAD로 바꾼다. 기준이 없으면 전부 배포한다 |
| `all` | 백엔드 11개 · 콘솔 · 토픽 전부. 성공하면 `DEPLOYED_COMMIT`을 HEAD로 바꾼다. 처음 배포는 이것으로 한다 |
| 쉼표 목록 | 예: `order-service,api-gateway`. 이름은 위의 모듈과 `topics`. `DEPLOYED_COMMIT`은 그대로 둔다 |

| 옵션 | 뜻 |
|---|---|
| `--env-file PATH` | compose env 파일. 없으면 env `ENV_FILE` |
| `--base COMMIT` | `changed`의 기준을 이 커밋으로 바꾼다 |
| `--dry-run` | 고른 대상과 실행할 명령만 출력한다 |
| `--files-from PATH` | git diff 대신 이 파일의 경로 목록으로 고른다 (`--dry-run`과 함께, 매핑 확인용) |

| env | 기본값 | 뜻 |
|---|---|---|
| `DEPLOYED_COMMIT_FILE` | checkout 루트의 `DEPLOYED_COMMIT` | 지난 배포 커밋을 적는 파일 (미추적) |
| `GRADLE_WORKERS` | `2` | `org.gradle.workers.max` (build-arg) |
| `CONSOLE_BACKEND_DEFAULT` | `mixed` | 콘솔 이미지의 기본 백엔드 모드 (`demo` · `gateway` · `mixed`, [client/README.md](../client/README.md)) |

## 하는 일 (순서)

1. **토픽**: 대상에 토픽이 있으면 `infra/kafka/create-topics.sh` (`infra-kafka` 컨테이너 안의 CLI).
2. **빌드 대상 채우기**: 빌드하지 않는 모듈에 `up`을 걸어야 하는데(설정 재기동의 플랫폼 · compose 변경) `commerce-<module>` 이미지가 호스트에 없으면 그 모듈도 빌드한다.
3. **이미지**: `git archive HEAD`를 임시 폴더에 풀어 컨텍스트로 쓴다(커밋하지 않은 변경은 들어가지 않는다). 대상마다 하나씩 `docker compose build <module>`을 부른다. Dockerfile의 `build` 단계가 빌드 대상의 `:bootJar`를 Gradle 한 번으로 만들고, 첫 이미지 뒤의 모듈은 그 레이어를 캐시로 쓴다. Gradle 사용자 홈은 BuildKit의 캐시 마운트(`commerce-gradle`)다. **하나라도 실패하면 여기서 멈추고, 떠 있는 컨테이너는 그대로다.**
4. **기동**: `config-server` · `discovery-server`가 대상이거나 설정 재기동 · compose 변경이 있으면 먼저 `up -d --wait`. 그다음 나머지 대상을 `up -d --no-deps`. `deploy/docker-compose.yml`이 바뀌었으면 떠 있는 모듈 전부에 `up -d`를 걸어 compose가 정의가 바뀐 것만 다시 만들게 한다. `up`은 빌드 · pull을 하지 않는다(`--no-build --pull never`).
5. **재기동**: 설정(`config-repo/<svc>.yml`)만 바뀐 서비스는 `restart`한다 (기동 때 Config Server에서 설정을 받는다).
6. **버전 출력**: 로그의 `deploy.versions <module>=<VERSION>` 줄이 이번 배포 뒤에 떠 있는 컨테이너의 버전이다.
7. **기록**: `changed` · `all`이 성공하면 `DEPLOYED_COMMIT`에 HEAD를 적는다.

## VERSION

루트 `VERSION`이 이미지에 남는 버전(라벨, 콘솔의 `/version.txt`)의 정본이다. `.githooks/pre-commit`이 커밋마다 끝자리를 1 올린다. **직접 고치지 않는다.** 큰 자리는 `VERSION_BUMP=minor git commit ...`(또는 `major`), 올리지 않으려면 `VERSION_BUMP=none`. 새로 클론하면 `git config core.hooksPath .githooks`.

- GitHub에서 머지한 커밋은 훅을 거치지 않는다. 브랜치의 마지막 커밋이 올린 값이 그대로 배포된다.
- 두 브랜치가 같이 올리면 머지할 때 `VERSION`이 충돌한다. 큰 쪽보다 하나 올린 값으로 맞춘다.
- 훅 없이 만든 커밋(웹 편집 등)은 VERSION이 그대로라 버전만으로는 앞 커밋과 구별되지 않는다. 정확한 커밋은 revision 라벨로 본다.

## 바뀐 파일 → 대상

정본은 `deploy/deploy.sh`의 `classify`다. 매핑은 `bash deploy/deploy-test.sh`로 확인한다.

| 바뀐 경로 | 대상 |
|---|---|
| `docs/**`, `*.md` | 없음 |
| `services/<svc>/**`, `platform/<x>/**` | 그 모듈 |
| `platform/config-server/src/main/resources/config-repo/<svc>.yml` | `config-server` 빌드 + `<svc>` 재기동 |
| `.../config-repo/application.yml` | `config-server` 빌드 + gateway · 서비스 8개 재기동 |
| `libs/**`, `build-logic/**`, `gradle/**`, 루트 `*.gradle.kts`, `gradle.properties`, `gradlew`, `Dockerfile`, `.dockerignore` | 백엔드 11개 전부 |
| `client/**` (`*.md` 제외) | `console`. `client/`를 컨텍스트로 `client/Dockerfile`을 빌드한다 |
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

## 되돌리기

따로 남겨 둔 이미지가 없다. 예전 커밋의 내용을 다시 빌드한다. 빌드하는 만큼 시간이 걸린다.

1. 지금 떠 있는 버전 · 커밋을 본다: 지난 배포 로그의 `deploy.versions` 줄, 또는 `docker inspect -f '{{index .Config.Labels "org.opencontainers.image.revision"}}' commerce-<module>`.
2. 문제의 커밋을 `git revert`해 `master`에 머지하고, Jenkins `commerce-server`를 `SERVICE=<모듈 목록>`(또는 `changed`)으로 돌린다. Jenkins는 `master`를 빌드하므로 이 길이 기본이다.
3. 커밋을 통째로 체크아웃해 되돌릴 때는(수동) 그 커밋의 `deploy/deploy.sh`가 돈다. ADR-0017 전의 커밋은 레지스트리에 push하는 옛 스크립트이므로 이 방법을 쓰지 말고 revert한다.
4. DB 마이그레이션은 되돌아가지 않는다. 예전 코드가 지금 스키마로 도는지 먼저 본다.

## Jenkins

잡 `commerce-server` (Pipeline script from SCM, 이 저장소의 `Jenkinsfile`). 파라미터 `SERVICE`(기본 `changed`)를 그대로 `deploy.sh`에 넘긴다. 홈서버에서 하나씩 빌드하므로 오래 걸린다. 잡 타임아웃은 120분이다.

- Secret file `commerce-server-env`: `deploy/.env.example`의 키를 모두 채운 파일. **홈서버의 env 파일과는 따로 있는 사본이다.** env 키를 더하거나 값을 바꾸면 이 Secret file과 홈서버의 env 파일(수동 배포 · `infra/db/migrate.sh` · `infra/storage/init.sh` · `infra/seed/images.sh`가 읽는다)을 둘 다 고친다. 한쪽만 고치면 Jenkins 배포나 수동 작업 가운데 하나가 값이 없어 멈춘다.
- `DEPLOYED_COMMIT`은 잡 작업 공간에 남는다. 작업 공간을 지우면 다음 `changed`는 전부 배포한다.
- Jenkins 컨테이너의 Docker CLI에 compose · buildx 플러그인이 있어야 한다.

## 수동 배포 (홈서버)

수동 배포 폴더는 git clone이다. 변경 목록을 서버가 자기 checkout에서 계산한다.

```
cd ~/deploy-src/commerce-server
git fetch origin && git checkout --detach origin/master
bash deploy/deploy.sh --env-file ~/deploy-src/commerce.env --dry-run   # 대상 확인
bash deploy/deploy.sh --env-file ~/deploy-src/commerce.env
```

## 처음 한 번 (홈서버)

1. DB · 롤 · 스키마: [infra/db/README.md](../infra/db/README.md)의 "홈서버" 절.
2. 토픽: `bash infra/kafka/create-topics.sh` (`all` 배포도 한다).
3. env 파일 `~/deploy-src/commerce.env`(권한 600) → Jenkins Secret file `commerce-server-env`로 올린다.
4. 첫 배포는 `all`.
5. nginx: `deploy/nginx/sub.gijun.net.conf`를 `/etc/nginx/sites-available/sub.gijun.net`에 복사하고 reload (root).
6. 상품 데이터: 관리자의 등록 · 공개 API가 생기기 전까지는 `infra/seed/dev/catalog.sql`을 `commerce_catalog`에 넣는다 ([infra/seed/dev/README.md](../infra/seed/dev/README.md)). 조회만 되고 재고 · 사본은 생기지 않는다.
7. 상품 이미지 저장소: 공용 Garage(`infra-garage`, homeserver-infra)에 버킷 · 접근 키를 맞추고 시드 그림을 올린다. 순서는 [infra/storage/README.md](../infra/storage/README.md)의 "홈서버" 절 ([ADR-0013](../docs/adr/0013-product-image-upload-object-storage.md)).
8. 전시의 처음 내용: `display-service`의 상품 사본 채우기가 끝난 뒤(`commerce_display`의 `product_copy_backfill.completed_at`) `infra/seed/display.sh`로 기획전 · 배너 · 띠를 넣는다 ([infra/seed/README.md](../infra/seed/README.md)). 배너 그림은 7의 `images.sh`가 올린다.
9. 지표: lab-server 저장소의 Alloy scrape 대상에 `commerce-<module>:<포트>/actuator/prometheus` 11개를 더한다 (lab-server 소유).

## 주의

- 동시 빌드는 홈서버를 멈춘다 (trading 2026-11-28, load ~700 · swap 소진 · SSH 불통). 그래서 이미지는 하나씩 빌드한다. `docker compose build`를 대상 없이 직접 부르지 않는다. 빌드하는 동안 Gradle이 홈서버의 CPU · 메모리를 운영과 나눠 쓰고, 빌드에는 메모리 상한이 없다 (ADR-0017).
- Dockerfile은 BuildKit 전용이다 (`RUN --mount`).
- 뒤의 모듈에서 빌드가 실패하면 앞 모듈의 이미지는 이미 새것이다. 떠 있는 컨테이너는 옛 이미지로 계속 돌지만, 그 모듈에 다음 `up`이 걸리면 새 이미지로 바뀐다.
- 다시 빌드할 때마다 이름을 잃은 옛 이미지가 남는다. 디스크를 보고 `docker image prune`으로 지운다 (다른 프로젝트의 이름 없는 이미지도 함께 지워진다).
- Gradle 캐시는 BuildKit의 캐시 마운트(`commerce-gradle` · `commerce-client-gradle`)에 있다. 비우려면 `docker buildx prune --builder default`. 다음 배포가 의존성부터 다시 받는다. 예전의 볼륨 `commerce-gradle-cache`는 쓰지 않으니 지워도 된다.
