# ADR-0017. 이미지는 홈서버에서 docker compose build로 하나씩 만들어 바로 띄우고, 레지스트리를 쓰지 않는다

- 상태: Accepted · 2026-12-16
- 관련: [ADR-0009](0009-homeserver-deploy-registry-images.md)(이 결정이 그 "빌드 → push" · "pull → 기동" · "인증"을 대신한다. "어디에 · 무엇을"은 그대로다), [ADR-0014](0014-image-build-on-build-server.md)(이 결정이 대신한다), [deploy/README.md](../../deploy/README.md)

## 맥락
- ADR-0014는 빌드를 AWS EC2 빌드 서버로 옮겼다. 그 서버를 과금 때문에 없앴다(2026-12-14). 빌드할 곳은 홈서버(N100, 4코어 · RAM 32GB)뿐이고, 홈서버는 운영(Postgres · Kafka · 관측 · Gitea · 떠 있는 서비스)도 같이 한다.
- 빌드하는 곳과 띄우는 곳이 같으면 레지스트리는 이미지를 올렸다가 같은 호스트로 다시 받는 길이 된다. 남는 쓸모는 VERSION 태그로 빌드 없이 되돌리는 것 하나이고, 그 대신 토큰 · 로그인 · 같은 태그 확인 · 태그 정리가 든다.
- 이미지를 동시에 빌드하면 홈서버가 멈춘 적이 있다 (trading 2026-11-28).
- 개인 프로젝트의 배포를 `docker compose build` → `docker compose up -d` 하나로 맞춘다. 기준 구현은 lab-server다.

## 결정
- **compose에 `build:`를 두고 홈서버에서 빌드한다.** `deploy/deploy.sh`가 대상마다 `docker compose build <module>`을 **하나씩** 부른다. 원격 빌더를 고르는 길은 두지 않는다. 스크립트가 `BUILDX_BUILDER=default`로 고정해, 호스트에 다른 빌더가 골라져 있어도 이 호스트에서 빌드한다.
- **레지스트리에 push · pull하지 않는다.** 이미지 이름은 `commerce-<module>`이고 홈서버에만 있다. VERSION과 커밋은 라벨 `org.opencontainers.image.version` · `org.opencontainers.image.revision`으로 남긴다. 버전 태그를 로컬에 따로 쌓지 않는다.
- **모든 대상의 빌드가 끝난 뒤에만 컨테이너를 건드린다.** 하나라도 실패하면 멈추고, 떠 있는 컨테이너는 그대로다. `up`에는 `--no-build --pull never`를 줘 기동이 빌드나 pull을 시작하지 못하게 한다.
- 빌드하지 않는 모듈에 `up`을 걸어야 하는데(compose 정의 · 설정 변경) 그 이미지가 호스트에 없으면 빌드 대상에 더한다.
- **되돌리기는 예전 커밋의 내용을 다시 빌드하는 것이다.** 태그를 고르는 옵션은 두지 않는다.
- ADR-0014에서 그대로 잇는 것:
  - 루트 `Dockerfile`은 다단계이고 jar를 `build` 단계에서 만든다. `build` 단계는 모듈 이름을 쓰지 않고 `GRADLE_TASKS`(이번 대상들의 `:bootJar`)만 받으므로, 한 배포에서 Gradle은 첫 백엔드 이미지에서 한 번 돌고 나머지는 그 레이어를 캐시로 쓴다.
  - Gradle 사용자 홈은 BuildKit 캐시 마운트(`commerce-gradle` · `commerce-client-gradle`)다. Dockerfile 둘은 BuildKit 전용이다.
  - 빌드 컨텍스트는 `git archive HEAD`를 임시 폴더에 푼 것이다. 커밋한 것만 들어간다.
  - 부하는 힙 설정(`gradle.properties`)과 `GRADLE_WORKERS`(기본 2)로 누른다.

## 대안
- **홈서버에서 빌드하되 레지스트리 push · VERSION 태그를 남긴다**: 빌드 없이 몇 초에 되돌린다. 대신 같은 호스트 안에서 올렸다 받는 일과 토큰 · 태그 정리가 남고, 다른 개인 프로젝트와 배포 방식이 갈라진다.
- **로컬 이미지에 VERSION 태그를 붙여 쌓는다**: 레지스트리 없이도 바로 되돌린다. 대신 태그가 붙은 이미지는 `docker image prune`으로 지워지지 않아 모듈 12개의 정리 규칙을 따로 둬야 한다.
- **`docker compose build`를 한 번에 부른다**: 명령이 하나다. 대신 compose가 여러 이미지를 한꺼번에 빌드해 홈서버의 운영을 밀어낸다.
- **빌드 서버를 다시 만든다**: 홈서버 부하가 없다. 대신 과금된다. 배포 빈도에 비해 비싸다.

## 결과
- 배포하는 동안 Gradle · Kotlin 컴파일이 홈서버의 CPU · 메모리를 운영과 나눠 쓴다. 이미지를 하나씩 빌드하고 Gradle worker를 묶는 것이 막는 장치의 전부다. BuildKit의 `RUN`에는 메모리 상한을 걸지 않는다. 배포가 오래 걸리므로 Jenkins 잡 타임아웃은 120분이다.
- 되돌리기가 빌드만큼 걸리고, 예전 코드가 지금 빌드되지 않으면 되돌릴 수 없다. 급할 때 바로 바꿔 끼울 이미지가 없다.
- `docker ps`의 이미지 이름으로는 버전을 알 수 없다. 배포 로그의 `deploy.versions` 줄이나 컨테이너의 라벨로 본다.
- 앞의 모듈은 빌드되고 뒤의 모듈이 실패하면, 앞 모듈의 이미지 이름은 아직 배포하지 않은 이미지를 가리킨다. 떠 있는 컨테이너는 옛 이미지로 계속 돌고, 다음에 그 모듈에 `up`이 걸릴 때 새 이미지로 바뀐다.
- 다시 빌드할 때마다 이름을 잃은 옛 이미지가 남는다. 사람이 `docker image prune`으로 지운다.
- Gitea가 죽어도 배포할 수 있다. 기본 이미지(`eclipse-temurin` · `nginx`)와 의존성을 받는 인터넷은 있어야 한다.

## 되돌리는 조건
- 홈서버에서 빌드하는 동안 운영이 느려지거나 멈출 때 (빌드할 곳을 다시 정한다)
- 배포할 호스트가 둘 이상이 될 때 (이미지를 나눌 레지스트리가 필요하다)
