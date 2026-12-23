---
description: 아직 커밋되지 않은 코드 변경에 대한 테스트를 쓰고 돌린다
argument-hint: "[경로 | 모듈 | staged | norun]"
allowed-tools: Bash(git status:*), Bash(git diff:*), Bash(git log:*), Bash(git ls-files:*), Bash(git rev-parse:*), Bash(git branch:*)
---

커밋되지 않은 변경(새 코드 · 고친 코드)에 대한 테스트를 쓴다. 인자: `$ARGUMENTS`

## 지금 상태

- 브랜치: !`git branch --show-current`
- 변경: !`git status --short`
- 요약: !`git diff HEAD --stat`

## 대상

- 기본은 `HEAD` 와 다른 것 전부다: 고친 파일(`git diff HEAD`)과 새 파일(untracked). 인자가 `staged` 면 staged 된 것만, 경로 · 모듈 이름이면 그 아래만 본다.
- **프로덕션 소스의 변경만** 테스트 대상이다: `services/**/src/main`, `platform/**/src/main`, `libs/**/src/main`, `client/*/src/*Main`. 문서 · 설정 · 빌드 파일 · 테스트 자신은 대상이 아니다.
- 대상이 없으면 그렇다고 알리고 끝낸다.

## 지킬 것

- **프로덕션 코드를 고치지 않는다.** 테스트를 쓰기 쉽게 하려고 main 소스의 가시성 · 구조 · 시그니처를 바꾸지 않는다. 테스트가 프로덕션의 버그를 드러내면 그 테스트를 지우거나 기대값을 버그에 맞추지 말고, **실패하는 채로 두고 멈춰서** 무엇이 문서(F001 · F002)와 어긋나는지 알린다.
- **기대값은 설계 문서에서 가져온다.** 구현이 하는 대로 받아 적지 않는다. 판매 규칙 · 상태 전이 · 오류 코드와 status · 잠금은 `docs/design/F001`(전시는 F002)을 읽고 쓴다. 문서에 없어 구현이 정한 동작이면 테스트로 굳히되 그렇다고 알린다.
- 소스에 주석을 쓰지 않는다(KDoc · TODO 포함). 근거는 테스트 이름에 담는다.
- 이미 있는 테스트를 지우거나 약하게 만들지 않는다. 변경 때문에 깨진 기존 테스트는, 변경이 의도한 동작 변화일 때만 고치고 무엇을 왜 고쳤는지 알린다.
- 커밋 · push 하지 않는다(`/commit` 이 한다).

## 순서

### 1. 변경을 읽는다

`git diff HEAD` 와 새 파일을 읽고, 바뀐 **동작**을 목록으로 만든다: 새 공개 함수 · 분기 · 예외 · 상태 전이 · 쿼리 · 엔드포인트 · 리스너. 파일마다가 아니라 동작마다 센다.

### 2. 이미 있는 테스트를 본다

바뀐 코드마다 짝이 되는 테스트 파일(같은 패키지의 `<Name>Test`)과 그 안의 케이스를 읽는다. **이미 보는 동작은 다시 쓰지 않는다.** 같은 스펙에 케이스를 더하고, 짝이 없을 때만 새 스펙을 만든다. 픽스처 · 헬퍼(`*Fixtures`, `TestDatabase`, `WebFixtures.client(...)`, 스펙 안의 `fun TestDatabase.xxx()`)는 있는 것을 쓴다.

### 3. 계층에 맞는 방식으로 쓴다

같은 모듈의 기존 테스트를 본보기로 삼는다. 서버(루트 빌드)는 **Kotest `FunSpec`** 과 kotest 단언(`shouldBe` · `shouldThrow` · `shouldContainExactly` …)이다.

| 바뀐 곳 | 테스트 | 방식 |
|---|---|---|
| `domain/**` (모델 · VO · 순수 함수) | `<Name>Test` | 순수 단위 테스트. I/O 없음. 경계값(0 · 최대 · 초과)과 전이마다 한 케이스. 금액 · 수량 · 시한 같은 계산은 `kotest-property` 로 성질을 함께 본다. 시각은 고정 `Clock` |
| `application/handler/**` | `<Agg>CommandHandlerTest` · `<Agg>QueryHandlerTest` | `TestDatabase.migrated("<svc>")` 의 **진짜 PostgreSQL** 과 진짜 persistence 어댑터로 본다. 정상 경로와 오류마다 한 케이스, 실패했을 때 **아무것도 바뀌지 않았는지**까지. DB 가 아닌 협력 객체(다른 서비스의 클라이언트 · 메시지 포트 · 저장소 포트)는 mockk 또는 손으로 쓴 가짜 |
| `infrastructure/.../persistence/**` | `<Agg>TableTest`(왕복) · `<Agg>PersistencePortAdaptersTest` | 진짜 PostgreSQL. 표를 만들었으면 왕복 테스트, 쿼리마다 맞는 것 · 안 맞는 것 · 순서, 제약 위반이 어떤 예외로 바뀌는지. mock 으로 대신하지 않는다 |
| `infrastructure/.../inbound/web/**` | `<Agg>…WebAdapterTest` | `WebFixtures.client(<WebAdapter>)`(`RestTestClient` + `GlobalExceptionHandler` + `X-API-Version`). UseCase 는 손으로 쓴 가짜(받은 커맨드를 기록). 경로 · status · 응답 본문의 칸, 잘못된 입력이 400 이고 UseCase 를 부르지 않는지, 예외마다 F001 §6 의 status · 코드 |
| `infrastructure/.../inbound/message/**` (Kafka 리스너) | `<Name>ListenerTest` | 같은 이벤트를 두 번 넣어도 결과가 한 번인지(멱등), 멱등 기록이 도메인 변경과 같은 트랜잭션인지, DB 실패 때 ack 하지 않는지 |
| outbox 를 쓰는 명령 | 핸들러 테스트 안에서 | 도메인 변경과 outbox 행이 함께 생기고, 실패하면 둘 다 없는지. `eventId` 가 F001 §7 의 규칙대로 결정적인지 |
| `libs/contracts/**` | `<Name>Test` | VO 의 검증, 페이로드의 JSON 왕복. `CommerceTopics` 를 고쳤으면 `./gradlew :libs:contracts:generateTopics` 가 필요하다고 알린다(생성은 하지 않는다) |
| 새 WebAdapter · 패키지 · 포트 | (쓰지 않는다) | `<Svc>ArchitectureTest` 가 이름 · 경로 · 의존을 본다. 돌려서 통과하는지만 확인한다 |
| `client/**` | 같은 모듈의 기존 테스트 방식 그대로 | 순수 로직은 `core` 의 테스트로. 화면(`web`)의 컴포저블은 테스트를 쓰지 않고, 화면에서 뗄 수 있는 판정이 보이면 `core` 로 내리자고 알린다(스스로 옮기지 않는다). JS 테스트에는 mockk 를 쓸 수 없다 |

- mockk 는 **경계 밖의 협력 객체**에만 쓴다. 도메인 모델 · VO · 표 · 트랜잭션은 mock 하지 않는다. 상호작용을 세는 검증(`verify`)보다 결과 상태를 보는 단언을 먼저 쓴다.
- 스펙 클래스에 `@DisplayName` 을 쓰는 모듈이면 새 스펙에도 붙인다.

### 4. 이름

`test("…")` 의 이름은 한국어 문장으로 **조건과 결과**를 쓴다: "상위 분류가 비활성이면 CategoryInactiveException 이고 아무것도 만들지 않는다". 구현의 이름("renameCategory 테스트")을 쓰지 않는다. 용어는 F001 용어집을 따른다.

### 5. 돌린다

인자에 `norun` 이 없으면 바뀐 모듈의 테스트를 돌린다.

- 서버: `./gradlew :services:<svc>-service:spotlessApply :services:<svc>-service:test` (libs · platform 도 같은 식). 포맷은 테스트 소스에만 영향이 가는지 확인하고, 프로덕션 소스가 바뀌면 되돌리지 말고 알린다.
- 콘솔: `client/` 에서 `./gradlew :<module>:allTests`.
- JDK 25 가 필요하다. `JAVA_HOME` 이 없으면 `~/.jdks` 아래의 25 를 찾아 쓴다.
- 새 테스트가 실제로 돌았는지 결과에서 수를 센다(돌지 않은 테스트를 통과했다고 하지 않는다).
- 실패하면 테스트가 틀렸는지 코드가 틀렸는지 가린다. 테스트가 틀렸으면 고쳐서 다시 돌리고, 코드가 틀렸으면 위 "지킬 것"대로 멈춘다.

### 6. 알린다

- 동작마다: 어느 테스트가 보는지, 또는 왜 쓰지 않았는지(이미 있다 · 아키텍처 테스트가 본다 · 화면이라 쓰지 않는다).
- 더한 테스트 수(스펙별), 돌린 명령과 결과(전체 · 실패 수).
- 문서와 어긋나 멈춘 것, 문서에 없어 구현대로 굳힌 것.
- 돌리지 못한 것은 못 돌렸다고 적는다.
