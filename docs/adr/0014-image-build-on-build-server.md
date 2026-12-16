# ADR-0014. jar는 이미지 빌드 안에서 만들고, 이미지는 buildx 빌더가 주어지면 빌드 서버에서 빌드한다

- 상태: Superseded by [ADR-0017](0017-build-on-homeserver-without-registry.md) · 2026-12-09
- 관련: [ADR-0009](0009-homeserver-deploy-registry-images.md)(배포. 이 결정이 그 "빌드 → push"의 jar · 이미지 빌드 방식을 바꾼다), [ADR-0011](0011-console-client-kmp-compose-html.md), [deploy/README.md](../../deploy/README.md), homeserver-infra 저장소 `build-server/README.md`

## 맥락
- ADR-0009는 홈서버(N100, 4코어)에서 jar를 Gradle 한 번으로 만들고 이미지를 하나씩 빌드해 레지스트리에 push했다. 홈서버는 운영(Postgres · Kafka · 관측 · Gitea · 떠 있는 서비스)도 같이 하므로 Gradle · Kotlin 컴파일이 도는 몇 분 동안 운영과 CPU · 메모리를 나눠 썼다. 동시 빌드로 홈서버가 멈춘 적이 있다 (trading 2026-11-28).
- 빌드만 하는 서버가 생겼다: AWS EC2(2 vCPU · 8GB · x86_64, Docker · buildx, JDK 없음). 빌드할 때만 켜고, 켤 때마다 공인 주소가 바뀔 수 있다. 홈서버에는 이 서버를 가리키는 buildx 빌더(docker-container 드라이버, ssh 엔드포인트)가 있다.
- buildx 빌더는 클라이언트(홈서버의 Jenkins · 셸)가 보낸 빌드 컨텍스트를 받아 빌드 서버에서 빌드하고, push는 클라이언트의 레지스트리 로그인을 세션으로 넘겨받아 빌드 서버에서 내보낸다. 빌드 서버에 토큰이 남지 않는다.
- ADR-0009의 방식은 jar를 이미지 밖(홈서버의 Gradle 컨테이너)에서 만든다. 여기에 원격 빌더만 붙이면 가벼운 이미지 조립만 빌드 서버로 가고 무거운 Gradle은 홈서버에 남는다.
- ADR-0009가 jar를 이미지 밖에서 만든 까닭은 홈서버 Docker에 buildx가 없어 캐시 마운트를 쓸 수 없었기 때문이다. 이제 홈서버 Docker에 buildx가 있고, ADR-0009는 이것을 되돌리는 조건으로 적어 두었다.
- Jenkins와 배포(pull · 기동), 레지스트리(Gitea)는 홈서버에 그대로 있다.

## 결정

### jar는 이미지 빌드 안에서 만든다
- **루트 `Dockerfile`은 다단계다.** `build` 단계(`eclipse-temurin:25-jdk`)가 소스를 받아 Gradle을 돌려 bootJar를 `/jars/<module>.jar`로 모으고, 마지막 단계(`eclipse-temurin:25-jre`)가 `ARG APP`으로 jar 하나를 고른다. 모듈마다 Dockerfile을 두지 않는 것은 그대로다.
- **Gradle은 배포 한 번에 한 번만 돈다.** `build` 단계는 `APP`을 쓰지 않고 `GRADLE_TASKS`(이번 대상들의 `:bootJar` 목록)만 받는다. 같은 배포의 모든 모듈이 같은 소스 · 같은 `GRADLE_TASKS`로 빌드하므로 첫 이미지가 만든 `build` 레이어를 나머지가 캐시로 쓴다. 이미지는 하나씩 차례로 빌드한다.
- **Gradle 사용자 홈은 BuildKit 캐시 마운트다** (`/root/.gradle`, id `commerce-gradle`). 의존성과 Gradle 빌드 캐시(`org.gradle.caching=true`)가 빌더에 남아, 바뀌지 않은 모듈의 컴파일은 빌드 캐시에서 가져온다. named volume `commerce-gradle-cache`와 `deploy/jars/`는 쓰지 않는다.
- **빌드 컨텍스트는 `git archive HEAD`를 임시 폴더에 푼 것이다.** 커밋한 것만 들어간다. 루트 `.dockerignore`가 Gradle 빌드에 드는 경로(`build-logic` · `gradle` · `libs` · `platform` · `services` · 루트 Gradle 파일)만 통과시켜, 그 밖의 경로가 바뀌어도 `build` 레이어의 캐시가 깨지지 않는다.
- **콘솔도 같다.** `client/Dockerfile`은 이미 이미지 안에서 Gradle을 돌렸다. Gradle 사용자 홈을 캐시 마운트(id `commerce-client-gradle`)로 바꾸고 같은 빌더로 빌드한다. 컨텍스트는 `git archive HEAD:client`다.
- **Dockerfile 둘은 BuildKit 전용이다** (`RUN --mount`). `deploy.sh`는 `docker buildx build --push`로 빌드하고, buildx가 없으면 멈춘다. classic builder로는 빌드하지 않는다.
- 힙은 `gradle.properties`의 값(Gradle 2GB, Kotlin 데몬은 그 값을 따른다)과 `GRADLE_WORKERS`(기본 2)로 정한다. 빌드 서버(8GB)와 홈서버 양쪽에서 같은 값이다.

### 어디서 빌드하는가는 env가 정한다
- **env `COMMERCE_BUILDER`에 buildx 빌더 이름이 있으면 그 빌더에서 빌드한다** (`--builder`). 비어 있으면 그 호스트의 기본 빌더로 빌드한다. 같은 Dockerfile · 같은 명령이고 빌더만 다르다.
- **빌더 이름 · 주소를 저장소에 적지 않는다.** 빌드 서버의 주소는 바뀔 수 있고 인프라의 사정이다 (homeserver-infra 저장소). `deploy.sh`는 그 이름의 빌더가 없을 때만 env `COMMERCE_BUILDER_ENDPOINT`(docker 엔드포인트)로 docker-container 빌더를 만든다. Jenkins는 빌드마다 빈 `DOCKER_CONFIG`로 시작하므로 이 길로 빌더를 만들고, 빌드 서버 쪽 BuildKit 컨테이너와 캐시는 빌더 이름으로 이어져 다음 빌드가 다시 쓴다.
- **빌더가 지정됐는데 닿지 않으면 멈춘다.** 조용히 홈서버에서 빌드하지 않는다. 홈서버에서 빌드하는 것은 사람이 고른다: Jenkins 파라미터 `LOCAL_BUILD`, 수동은 `COMMERCE_BUILDER`를 비운다.
- **push는 빌드한 곳에서 나간다** (`--push`). VERSION · `latest` 두 태그와 라벨(version · revision)은 ADR-0009와 같다. 이미지는 OCI 색인이 아닌 단일 매니페스트로 올린다 (`--provenance=false`). 홈서버가 `docker manifest inspect` · `docker pull`로 같은 태그를 확인하는 방식과 Gitea 패키지 목록이 그대로다.
- **레지스트리 확인 · pull · 기동 · 롤백은 ADR-0009 그대로 홈서버에서 한다.** 롤백(`--tag`)은 빌드하지 않으므로 빌드 서버가 꺼져 있어도 된다.

## 대안
- **ADR-0009 그대로 두고 원격 빌더만 붙인다**: 바꿀 것이 `--builder` 하나다. 대신 jar를 홈서버의 Gradle 컨테이너가 만들므로 덜어 내려던 부하가 그대로 남고, jar 10개(수백 MB)를 빌드 컨텍스트로 빌드 서버에 올렸다가 이미지로 다시 받는다.
- **빌드 서버에 ssh로 들어가 Gradle을 돌린다 (JDK 설치, 소스 rsync)**: Dockerfile이 그대로다. 대신 빌드 서버에 JDK · 소스 · 레지스트리 토큰을 두고 관리해야 하고, 빌드 서버가 없을 때 홈서버에서 빌드하는 길이 다른 스크립트가 된다.
- **`docker buildx bake`로 이미지를 한꺼번에 빌드한다**: `build` 단계를 한 번의 solve에서 공유하고 push가 병렬이라 조금 빠르다. 대신 대상 목록에서 bake 파일을 만들어야 하고, 한 모듈의 실패가 어느 것인지 로그에서 덜 분명하다. 차례로 빌드해도 `build` 레이어는 캐시로 공유되어 Gradle은 한 번만 돈다.
- **항상 모든 모듈의 bootJar를 빌드한다 (`GRADLE_TASKS` 없음)**: Dockerfile이 단순하다. 대신 한 모듈만 바뀐 배포도 10개를 묶는다(컴파일은 빌드 캐시가 흡수하지만 bootJar 묶기는 매번 한다). 지금은 대상만 빌드한다.
- **classic builder용 길을 남긴다 (jar를 밖에서 만드는 옛 Dockerfile을 따로 둔다)**: buildx가 없는 곳에서도 돈다. 대신 Dockerfile과 빌드 경로가 둘이 되어 한쪽은 평소에 돌지 않는 채로 썩는다. buildx는 Docker의 기본 빌더이고 홈서버 · 빌드 서버에 모두 있다.
- **닿지 않으면 자동으로 홈서버에서 빌드한다**: 빌드 서버를 켜는 것을 잊어도 배포가 된다. 대신 빌드 부하가 예고 없이 홈서버로 돌아오고, 빌드 서버가 죽은 것을 아무도 모르게 된다.
- **GitHub Actions 등 밖의 CI가 빌드한다** (ADR-0009의 대안): 그때의 걸림돌(레지스트리 쓰기를 밖에 열어야 한다, 캐시를 러너에서 다시 맞춘다)이 그대로다. buildx 빌더는 push를 클라이언트의 로그인으로 하고 캐시를 빌더에 둔다.

## 결과
- 배포 중 홈서버가 하는 일은 컨텍스트 보내기 · 레지스트리 받기 · pull · 기동이다. Gradle · Kotlin 컴파일 · 이미지 조립은 빌드 서버에서 돈다.
- 빌드하는 배포는 빌드 서버가 켜져 있어야 한다. 꺼져 있으면 배포가 빌더 확인에서 멈추고, `LOCAL_BUILD`로 홈서버에서 빌드할 수 있다. 빌드 서버를 켜고 끄는 일과 주소를 맞추는 일은 이 저장소 밖(homeserver-infra)이다.
- Jenkins 컨테이너에 buildx 플러그인, 빌드 서버로 가는 ssh 설정(키 · known_hosts · 호스트 별칭), env `COMMERCE_BUILDER` · `COMMERCE_BUILDER_ENDPOINT`가 있어야 한다. buildx가 없으면 `LOCAL_BUILD`로도 빌드하지 못한다.
- 홈서버에서 빌드할 때(`LOCAL_BUILD`) Gradle은 BuildKit의 `RUN` 안에서 돈다. ADR-0009의 Gradle 컨테이너에 걸던 메모리 상한(`--memory 6g`)은 걸 수 없고, 힙 설정과 `GRADLE_WORKERS`만 남는다. 이미지를 하나씩 빌드하는 것은 그대로다.
- 캐시(레이어 · Gradle 사용자 홈)는 빌더마다 따로다. 빌드 서버의 캐시는 그 서버의 BuildKit 상태 볼륨에 있고 BuildKit의 GC가 디스크에 맞춰 지운다. 지워지면 다음 빌드가 의존성부터 다시 받는다. 빌더를 지우거나 이름을 바꾸면 캐시도 새로 시작한다.
- 이미지 레이어는 빌드 서버에서 홈서버의 레지스트리로 인터넷을 건너 올라온다. jre 베이스 레이어는 처음 한 번, 그 뒤로는 모듈마다 jar 레이어만 올라온다.
- 빌드 서버는 다른 저장소(lab-server)의 빌드와 같이 쓴다. 캐시 마운트 id에 `commerce`를 붙여 섞이지 않게 한다. 동시에 돌면 2 vCPU를 나눠 쓴다.
- `deploy/jars/`, `GRADLE_IMAGE` · `GRADLE_CACHE_VOLUME` · `GRADLE_MEMORY`가 없어졌다. 홈서버의 볼륨 `commerce-gradle-cache`는 지워도 된다.

## 되돌리는 조건
- 빌드 서버를 없앨 때: `COMMERCE_BUILDER`를 비우면 홈서버에서 빌드한다. Dockerfile · 스크립트는 그대로다.
- 레지스트리를 홈서버 밖으로 옮길 때 (push 경로와 인증을 다시 본다)
- 모듈이 늘어 차례로 빌드하는 시간이 길어질 때 (bake로 한꺼번에 빌드하는 것을 다시 본다)
