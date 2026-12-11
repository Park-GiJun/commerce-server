---
description: Jenkins 잡 commerce-server 로 배포하고 끝날 때까지 지켜본 뒤 결과를 확인한다
argument-hint: "[모듈 목록 | changed | all | rollback <VERSION> <모듈 목록> | local]"
allowed-tools: Bash(git status:*), Bash(git diff:*), Bash(git log:*), Bash(git fetch:*), Bash(git rev-parse:*), Bash(git branch:*)
---

홈서버에 배포한다. 인자: `$ARGUMENTS`

배포의 정본은 `deploy/README.md` 다. 이 명령은 그 문서의 Jenkins 경로를 실행하는 순서만 적는다. 어긋나면 README 가 맞다.

## 지금 상태

- 브랜치: !`git branch --show-current`
- HEAD: !`git log --oneline -1`
- VERSION: !`cat VERSION`
- 작업 트리: !`git status --short`

## 지킬 것

- **배포는 Jenkins 잡 `commerce-server`(`https://jenkins.gijun.net`)로만 한다.** 홈서버에 SSH 로 들어가 `deploy/deploy.sh` 를 직접 돌리지 않는다. Jenkins 를 쓸 수 없으면 우회하지 말고 멈춰서 알린다.
- **자격을 출력 · 로그 · 파일 · 커밋에 남기지 않는다.** 환경 변수 `JENKINS_USER` · `JENKINS_TOKEN` 이 있으면 그것을, 없으면 메모리 `deploy-via-jenkins` 가 가리키는 파일의 값을 셸 변수로만 읽어 쓴다. 둘 다 없으면 멈춘다. 저장소에 자격 파일의 경로 · 계정 · 주소를 적지 않는다.
- **Jenkins 는 `origin/master` 를 빌드한다.** 로컬에만 있는 커밋 · 커밋하지 않은 변경은 배포되지 않는다.
- 코드를 고치지 않는다. `VERSION` 을 손으로 고치지 않는다.
- 같은 잡이 이미 돌고 있으면 새로 걸지 않고 그 빌드를 지켜본다(잡은 동시 실행을 막는다).

## 순서

### 1. 배포할 수 있는 상태인지 본다

1. `git fetch origin` 뒤에 `origin/master` 의 커밋과 `VERSION`(`git show origin/master:VERSION`)을 확인한다. **배포되는 것은 이 커밋이다.**
2. 로컬 `master` 가 `origin/master` 보다 앞서 있거나 작업 트리에 변경이 있으면, 그것은 이번 배포에 들어가지 않는다고 알린다. 사용자가 방금 한 작업을 배포하려는 것으로 보이는데 push 되지 않았으면 **멈추고** `/commit` 을 먼저 하라고 알린다.
3. Jenkins 에 닿는지, 잡이 실행 가능하고 대기 · 실행 중이 아닌지 본다 (`/job/commerce-server/api/json?tree=buildable,inQueue,lastBuild[number,building,result]`).

### 2. 대상을 정한다

인자가 대상을 정하면 그대로 쓴다.

| 인자 | Jenkins 파라미터 |
|---|---|
| 모듈 목록 (예: `catalog-service,console`) | `SERVICE=<목록>` |
| `all` | `SERVICE=all` |
| `changed` | `SERVICE=changed` (Jenkins 작업 공간의 `DEPLOYED_COMMIT` 기준. 기준이 오래됐으면 백엔드 전부를 다시 빌드할 수 있다고 먼저 알린다) |
| `rollback <VERSION> <모듈 목록>` | `TAG=<VERSION>`, `SERVICE=<목록>` (빌드 없이 그 태그를 pull) |
| `local` 이 함께 있으면 | `LOCAL_BUILD=true` (빌드 서버 없이 홈서버에서 빌드. 사용자가 인자로 줄 때만 쓴다) |

인자가 없으면 **바뀐 것으로 대상을 고른다.**

1. 기준 커밋: Jenkins 의 마지막 성공 빌드가 배포한 커밋(`/job/commerce-server/lastSuccessfulBuild/api/json` 의 `lastBuiltRevision.SHA1`). 그 빌드가 일부 모듈만 올렸을 수 있으니, 가능하면 그 빌드 로그의 `deploy.tags` 줄(모듈별 떠 있는 태그)도 읽어 지금 상태로 삼는다.
2. `git diff --name-only <기준>..origin/master` 의 경로를 `deploy/README.md` 의 "바뀐 파일 → 대상" 표로 모듈에 맞춘다. 요약:
   - `services/<svc>/**`, `platform/<x>/**` → 그 모듈
   - `libs/**`, `build-logic/**`, `gradle/**`, 루트 `*.gradle.kts`, `Dockerfile` → 백엔드 10개 전부
   - `client/**`(`*.md` 제외) → `console`
   - `infra/kafka/**` → `topics`
   - `docs/**`, `*.md`, `VERSION`, `.githooks/**`, `.claude/**`, `deploy/**`(compose 제외) → 없음
   - `config-repo/**`, `deploy/docker-compose.yml`, `infra/db/**`, `infra/storage/**`, `infra/seed/**` 가 바뀌었으면 README 의 해당 행을 읽고 따른다. **`infra/db/**` 가 바뀌었으면 마이그레이션이 배포에 들어 있지 않다는 것을 알리고, 적용 여부를 사용자에게 확인받기 전에는 그 서비스를 배포하지 않는다.**
3. 고른 대상이 없으면 배포할 것이 없다고 알리고 끝낸다.
4. 고른 대상 · 배포될 커밋 · `VERSION` 을 한 줄로 알리고 진행한다. 다시 묻지 않는다. 단, 대상이 백엔드 전부(10개)이거나 `all` 이면 시간이 오래 걸리고 전부 재기동되므로 실행 전에 `AskUserQuestion` 으로 확인한다.

### 3. 잡을 실행한다

crumb 을 받아(쿠키를 같은 요청 묶음에서 쓴다) `POST /job/commerce-server/buildWithParameters` 에 `SERVICE` · `TAG` · `LOCAL_BUILD` 를 보낸다. 201 과 `Location`(queue item)을 확인하고, queue item 에서 빌드 번호를 얻는다.

### 4. 끝날 때까지 지켜본다

빌드가 끝날 때까지 상태를 본다(`/job/commerce-server/<번호>/api/json?tree=building,result`). 오래 걸리므로 `run_in_background` 로 돌리고 알림을 기다린다. 앞에서 sleep 으로 기다리지 않는다. 끝나면 `consoleText` 의 끝부분과 `deploy.tags` 줄을 읽는다.

### 5. 결과를 확인한다

- **성공**: `deploy.tags` 로 대상 모듈이 새 `VERSION` 이 됐는지 본다. 공개 주소로 확인한다 — `https://sub.gijun.net/` 이 200 이고, 백엔드를 올렸으면 `GET https://sub.gijun.net/api/categories` 가 200 인지 본다. 대상이 다른 서비스면 그 서비스의 공개 조회 하나를 고른다. 토큰이 필요한 호출 · 상태를 바꾸는 호출은 하지 않는다.
- **실패**: 로그에서 멈춘 자리를 찾아 그대로 알린다. 흔한 경우:
  - 빌더에 닿지 않는다(빌드 서버가 꺼져 있다) → 아무것도 바뀌지 않았다. 빌드 서버를 켜거나 `local` 로 다시 돌릴 수 있다고 알리고 멈춘다. 스스로 `LOCAL_BUILD` 로 바꾸거나 인스턴스를 켜지 않는다.
  - `:<VERSION>` 이 다른 커밋으로 이미 있다 → `VERSION` 을 올린 커밋이 필요하다고 알린다(머지 커밋 · 훅 없이 만든 커밋).
  - 기동 실패 → 어느 컨테이너인지와 로그의 오류 줄을 알린다. 되돌리려면 `rollback <이전 VERSION> <모듈>` 이라고 알려 주되 스스로 롤백하지 않는다.
  - 실패한 배포를 다른 파라미터로 다시 거는 일은 사용자가 정한다.

### 6. 알린다

빌드 번호 · 결과, 배포된 커밋과 `VERSION`, 모듈별 태그(바뀐 것과 그대로인 것), 확인한 것과 확인하지 않은 것을 알린다. 빌드 서버가 켜져 있으면 켜져 있다고 한 줄 덧붙인다(끄는 것은 사용자가 정한다).
