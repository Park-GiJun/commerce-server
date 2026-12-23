---
description: 변경을 살펴 prefix(type[scope])까지 채운 커밋 메시지로 커밋하고 push 한다
argument-hint: "[제목에 넣을 말 | scope | nopush]"
allowed-tools: Bash(git status:*), Bash(git diff:*), Bash(git log:*), Bash(git add:*), Bash(git commit:*), Bash(git -c core.hooksPath=.githooks commit:*), Bash(git branch:*), Bash(git rev-parse:*), Bash(git push:*), Bash(git fetch:*)
---

지금 작업 트리의 변경을 커밋하고 push 한다. 인자: `$ARGUMENTS`

## 지금 상태

- 브랜치: !`git branch --show-current`
- 변경: !`git status --short`
- 요약: !`git diff HEAD --stat`
- 최근 커밋: !`git log --no-merges --format=%s -8`

## 순서

1. `git diff HEAD`(새 파일은 직접 읽는다)로 **무엇이 왜 바뀌었는지** 파악한다. 파일 이름만 보고 쓰지 않는다.
2. 커밋에 넣지 않을 것을 먼저 거른다.
   - 시크릿 · 접속 정보(`.env*`, 키, 토큰, 호스트 IP)가 보이면 **커밋하지 않고 멈춰서 알린다.**
   - 서로 상관없는 변경이 섞여 있으면 묶음을 나눠 묶음마다 커밋한다(예: 리팩터링과 기능, 서버와 콘솔). 나눌지 애매하면 어떻게 나눌지 한 줄로 알리고 나눈다.
   - 사용자가 일부만 staged 해 두었으면 staged 된 것만 커밋한다. 아무것도 staged 되지 않았으면 변경 전부를 대상으로 본다.
3. 아래 규칙으로 메시지를 만든다.
4. `git add <파일들>`(묶음에 드는 파일만 이름으로, `git add -A` 는 쓰지 않는다) 뒤에 커밋한다. `core.hooksPath` 가 잡혀 있지 않은 clone 이라 **반드시** 아래처럼 훅을 지정한다. `VERSION` 은 훅이 올린다. 손으로 고치지 않는다.

   ```
   git -c core.hooksPath=.githooks commit -F - <<'EOF'
   <메시지>
   EOF
   ```

   문서만 바뀐 커밋도 같은 명령을 쓴다. 큰 자리를 올리라는 말이 인자에 있으면 `VERSION_BUMP=minor`(또는 `major`)를 앞에 붙인다.
5. 커밋이 끝나면 **push 한다.** 지금 브랜치를 `git push origin <브랜치>` 로 올린다(upstream 이 없으면 `-u`). 인자에 `nopush` 가 있으면 push 하지 않는다.
   - `master` 에 직접 커밋 · push 하게 되는 상황이면 커밋 전에 그 사실을 한 줄로 알린다(막지는 않는다).
   - push 가 거절되면(원격이 앞서 있다) `--force` 를 쓰지 않는다. `git fetch` 로 원격이 무엇을 앞섰는지 확인해 알리고 멈춘다.
   - PR 은 만들지 않는다. 배포도 하지 않는다.
6. `git log --oneline -1` 과 `git status --short --branch` 로 결과를 확인하고, 커밋 해시 · 제목 · 올라간 `VERSION` · push 결과(원격과 같은지)를 알린다.

코드를 고치지 않는다. 커밋을 위해 포맷 · 리팩터링 · 수정을 하지 않고, 문제(컴파일이 안 될 것 같은 변경, 주석이 들어간 `*.kt`, 규칙 위반)를 보면 **커밋을 멈추고 알린다.**

## 메시지 형식

```
<type>[<scope>] : <제목>

- <영역>: <무엇을 어떻게 바꿨나>
- <영역>: ...

Co-Authored-By: <세션이 알려 준 attribution 줄>
```

- 첫 줄은 `type[scope] : 제목`. 콜론 앞뒤에 공백을 둔다. 제목은 한국어 평서문("~한다", 또는 명사구)으로 **무엇이 달라지는지**를 쓴다. 마침표 없음.
- 본문은 `-` 목록. 줄마다 영역(계층 · 파일 · 문서)을 앞에 적고 바뀐 내용을 적는다. 클래스 · 경로 · 오류 코드 같은 식별자는 그대로 쓴다. 한 줄로 충분한 작은 커밋은 본문을 생략한다.
- 검증한 것이 있으면 마지막 항목으로 적는다(예: `- JDK 25 로 ./gradlew :services:catalog-service:build 통과`). **이 대화에서 실제로 돌린 것만** 적는다. 돌리지 않았으면 적지 않는다.
- 계획 문서(`docs/plan`)의 단계를 진행시킨 커밋이면 제목 끝에 `(M1-03 단계 6)` 처럼 단계를 붙인다.
- 끝의 attribution 줄은 세션의 지시(system-reminder)가 준 것을 그대로 쓴다. 지시가 없으면 넣지 않는다.

### type

| type | 언제 |
|---|---|
| `feat` | 동작이 새로 생기거나 달라진다 (API · 화면 · 규칙) |
| `fix` | 틀린 동작을 고친다 |
| `refactor` | 동작은 그대로고 구조 · 이름 · 자리만 바뀐다 |
| `test` | 테스트만 더하거나 고친다 |
| `docs` | 문서만 바뀐다 (`docs/**`, `*.md`) |
| `style` | 화면의 모양 · 문구만 바뀐다 (콘솔의 CSS · 텍스트) |
| `build` | 빌드 · 의존성 · 이미지 · 배포 스크립트 |
| `chore` | 그 밖의 잡일 (설정, 도구, `.claude`) |

코드와 그 코드의 테스트 · 문서가 함께 바뀌면 코드의 type 을 쓴다(`feat` 커밋 안에 테스트와 계획 기록이 들어간다).

### scope

바뀐 파일의 자리로 정한다. 인자에 scope 가 있으면 그것을 쓴다.

| 바뀐 곳 | scope |
|---|---|
| `services/<svc>-service/**` | `user` · `catalog` · `inventory` · `cart` · `order` · `payment` · `shipping` · `display` |
| `platform/api-gateway` · `discovery-server` · `config-server` | `gateway` · `discovery` · `config` |
| `libs/kernel` · `libs/shared` · `libs/contracts` · `libs/api` | `kernel` · `shared` · `contracts` · `api` |
| `client/**` | `client` |
| `infra/**`, `dev` | `infra` (로컬 환경만이면 `dev`) |
| `deploy/**`, `Dockerfile`, `Jenkinsfile` | `deploy` |
| `build-logic/**`, `gradle/**`, 루트 `*.gradle.kts` | `build` (의존성 버전만이면 `deps`) |
| `docs/adr` · `docs/design` · `docs/plan` | `adr` · `design` · `plan` (type 은 `docs`) |
| `CLAUDE.md`, `.claude/**` | `claude` |

- 문서만 바뀌었는데 한 영역의 문서면 그 영역을 쓴다 (`docs[client]`, `docs[deploy]`).
- 두 영역에 걸치면 변경의 **중심**인 쪽 하나를 고른다. 중심을 고를 수 없으면 커밋을 나눌 신호다.
- 목록에 없는 scope 가 필요하면 `git log` 에서 이미 쓴 이름을 먼저 찾는다.

### 예

```
feat[catalog] : 분류 이름 변경 · 비활성화 API (M1-03 단계 6)

- web: PATCH /api/admin/categories/{categoryId}, POST /api/admin/categories/{categoryId}/deactivate
- application: RenameCategoryUseCase · DeactivateCategoryUseCase, 행을 FOR UPDATE 로 잠그고 판단한다
- domain: CategoryModel.rename · deactivate, CATEGORY_HAS_ACTIVE_CHILDREN
- test: 핸들러 · 영속성은 embedded-postgres, 웹 어댑터는 RestTestClient
```

```
refactor[catalog] : 예외를 애그리거트별 패키지로 옮긴다
```

```
docs[adr] : ADR-0015 를 Accepted 로 올린다
```
