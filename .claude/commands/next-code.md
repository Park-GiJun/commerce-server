---
description: 계획(docs/plan) · 설계(docs/design, docs/adr) · 현재 코드를 읽고, 사용자가 다음에 쓸 코드를 파일 · 시그니처 단위로 짚어 준다 (읽기 전용)
argument-hint: "[범위] (선택. 예: order-service, M1/05 reservation, M5/07 — 없으면 진행 중인 단계에서 고른다)"
allowed-tools: Read, Bash, Glob, Grep
---

# /next-code — 다음에 쓸 코드 짚기

`/next-step`이 "다음 업무 로직이 어떤 순서로 무엇을 하는지"를 설명한다면, 이 명령은 **"그 작업에서 지금 어떤 파일에 무엇을 쓸지"** 를 구체적으로 짚는다.
`/guide`는 사용자가 지정한 기능의 가이드를 주고, `/next-step` · `/next-code`는 `docs/plan`의 진행 중 단계에서 다음 것을 스스로 고른다.
**읽기 전용**이다. 코드는 사용자가 쓴다 (CLAUDE.md "누가 무엇을 만드는가"). 파일을 만들거나 고치지 않고, 구현 본문을 대신 쓰지 않는다. 시그니처 · 표 정의 · 계약 수준의 짧은 스니펫까지만 보여 준다.

## 입력

- 범위: **`$ARGUMENTS`** (선택). 주면 그 모듈 · 단계 안에서만 고른다. 없으면 진행 중인 단계에서 고른다.

## 절차

### 1. 지금 무엇을 하는 중인지 (병렬로 실행)
- `git status --short`, `git diff --stat`, `git log --oneline -15`: 커밋 안 된 변경이 있으면 **그 작업을 이어 쓰는 것**이 1순위다. 바뀐 파일을 읽는다.
- `docs/plan/M<n>-*.md` 머리의 "상태" 줄로 진행 중인 마일스톤을 찾고, 단계 파일(`docs/plan/M<n>/<NN>-<slug>.md`)의 `- [ ]` 항목을 줄 번호와 함께 뽑는다 (`grep -n "\[ \]"`). 다음 단계의 파일이 아직 없으면(단계 파일은 그 단계를 시작할 때 만든다) 마일스톤 파일의 "단계" 표와 그 아래 "할 일" 묶음을 본다.
- 범위가 주어졌으면 그 모듈의 현재 패키지 트리(`services/<svc>-service/src/**/*.kt`, 콘솔이면 `client/<module>/src`)를 본다.
- 같은 서비스나 이웃 서비스에 비슷한 것이 이미 구현돼 있으면 그 파일을 본보기로 삼는다.

### 2. 쓸 수 있는 상태인지 확인
- 고른 항목이 기대는 설계(`docs/design/F001` · `F002`, `docs/adr/`)를 찾는다. **설계가 없거나 "미정"이면 코드를 짚지 않는다.** 무엇이 먼저 문서로 정해져야 하는지와 그 문서 자리만 알린다 (CLAUDE.md "코드보다 문서 먼저"). 마일스톤 파일의 "먼저 정할 설계"에 그 단계의 항목이 남아 있으면 거기에 걸린다.
- 이름을 지어야 하면 F001 §3 용어(전시는 F002 §3)를 먼저 본다. 용어집에 없으면 "용어집에 먼저 추가"라고 적는다.
- 토픽 · 페이로드 · `eventId`가 필요하면 `libs/contracts`의 `CommerceTopics` · `<Event>V<N>` · `EventIds`에 계약이 있는지 본다. 없으면 계약이 먼저다. `CommerceTopics`를 고치는 일이면 `./gradlew :libs:contracts:generateTopics`와 `TopicsFileTest`가 따라온다.
- 값이 필요하면 VO가 있는지 본다. 여러 서비스가 쓰는 값은 `libs/contracts/vo`, 한 서비스의 값은 `domain/<aggregate>/vo`다. 없으면 VO가 먼저다.
- 표가 필요하면 `infra/db/<svc>/V*.sql`에 마이그레이션이 있는지 본다. 없으면 마이그레이션이 먼저다 (적용한 V 파일은 고치지 않고 새 번호, ADR-0007).
- 오류가 필요하면 `shared/domain/exception/<Svc>ErrorCode`와 F001 §6 · F002 §6의 오류 표에 있는지 본다.

### 3. 다음 코드 단위 고르기
하나만 고른다. 안쪽에서 바깥쪽 순서를 따른다.

1. `libs/contracts` 계약 · 공유 VO, `infra/db/<svc>` 마이그레이션 (다른 코드를 막는 것)
2. `domain/<aggregate>/` — 모델(`<Name>Model`), vo(`@JvmInline value class`), enums, 순수 계산 함수(`service`), 예외(kernel `DomainException` 카테고리), 그리고 `shared/domain/exception/<Svc>ErrorCode`
3. `application/` — `dto/command` · `dto/query` · `dto/result` · `dto/condition`(persistence 포트가 받는 조회 조건), `port/inbound/<Agg>CommandUseCases.kt` · `<Agg>QueryUseCases.kt`(1 UseCase = 1 메서드), `port/outbound/{persistence, message, cache, client, storage, security}`(접미사 `Persistence` · `Message` · `Cache` · `Client` · `Storage` · `Security`), `handler/<Agg>CommandHandler` · `<Agg>QueryHandler`
4. `infrastructure/adapter/outbound/` — `persistence/<aggregate>/<Agg>Table`(+ `toModel` · `assign`) · `<Agg>PersistencePortAdapters`, 그 밖의 포트 어댑터(`message` · `client` · `storage` · `security`)
5. `infrastructure/adapter/inbound/` — `web/<aggregate>/<Agg>[Admin|Internal]{Command|Query}WebAdapter` + `dto/`(`from()` · `toCommand()` · `toQuery()`), `message/`의 Kafka 리스너, `job/`의 기동 · 주기 작업
6. 테스트 — `<Agg>TableTest`(진짜 PostgreSQL 왕복), 도메인 단위 테스트, 핸들러 · 어댑터 · 리스너 테스트, `<Svc>ArchitectureTest`

짚을 때 클래스마다 이 저장소의 규칙을 함께 건다.

- 핸들러: 트랜잭션은 핸들러가 `TransactionPort`로 연다. 명령은 `write { }`, 명령 안의 조회 · 쓰고 바로 읽기는 `read { }`, QueryHandler의 조회 API만 `query { }`(ADR-0010의 엔드포인트 표). 한 핸들러가 command UseCase와 query UseCase를 함께 구현하지 않는다. Spring 어노테이션은 `@Service` 하나다.
- 감사 컬럼이 있는 표(`category` · `product` · `app_user` · `cart_line` · `promotion` · `exhibition`)를 만들거나 고치는 명령: WebAdapter가 `X-User-Id`를 커맨드의 `actorId`(`UserId`)로 넘기고, 핸들러가 `Clock` 시각과 함께 적는다. 고치는 명령은 `updated_*`를 함께 바꾼다 (ADR-0016).
- WebAdapter: `Admin`은 `/api/admin`, `Internal`은 `/internal`로 시작하고 조회만 있다(`*InternalCommandWebAdapter`는 없다). `*CommandWebAdapter`는 command UseCase만, `*QueryWebAdapter`는 query UseCase만 의존한다.
- 리스너: 일반 함수이고 레코드를 받은 스레드에서 끝까지 처리한다. `runBlocking` 경계를 두지 않고 다른 스레드로 넘기지 않는다. 처리가 끝난 뒤 `acknowledge()`. 멱등 기록(`processed_event`, `consumer`는 `<서비스 이름>.<subject>-<event>`)은 도메인 변경과 같은 트랜잭션이다.
- 다른 서비스로 나가는 변경: outbox에 같은 트랜잭션으로 적는다 (ADR-0005). 서비스 간 조회 클라이언트는 `@FeignClient(name = "<svc>-service")` + `@GetMapping`이고 `outbound/client` 안에 둔다. `url` · fallback을 적지 않고, connect · read timeout은 부르는 서비스의 yml(`spring.cloud.openfeign.client.config.<svc>-service`)에 적는다 (ADR-0019). `TransactionPort` 블록 안에서 부르지 않는다.
- 포트 · 핸들러 · WebAdapter는 전부 일반 `fun`(`suspend` · 코루틴 · Reactor 없음, ADR-0018), 소스에는 주석을 쓰지 않는다.

콘솔(M4, `client/`)의 단계가 걸리면 `client/README.md`의 계층(contract · core · demo · web) 순서로 같은 형식으로 짚는다.

### 4. 보고 (한국어, 자세하게)

사용자가 보고만 보고 바로 쓸 수 있을 만큼 **자세하게** 쓴다. 구현 본문은 여전히 쓰지 않지만, 값 · 동작 규칙 · 경계 사례 · 테스트는 빠짐없이 적는다.
보고 전에 지금 상태를 실제로 확인한다. **영향받는 모듈의 테스트만** 돌려(`./gradlew :services:<svc>-service:test`, 더 좁으면 `--tests`. `libs/**`가 걸리면 `:libs:<모듈>:test`. 콘솔은 `client/`에서 `./gradlew :<module>:allTests`) 깨진 테스트와 그 이유를 본다. 루트 `./gradlew build` · 전체 테스트는 돌리지 않는다. 커밋 안 된 변경이 없고 문서만 걸린 상태면 돌리지 않는다. JDK 25가 필요하다. `JAVA_HOME`이 없으면 `~/.jdks` 아래의 25를 찾아 쓴다. 무엇을 돌렸고 무엇을 돌리지 않았는지, 돌릴 수 없었으면 그 사실과 이유를 적는다.

```
**지금 위치**: <마일스톤/단계> — <이어 쓰는 작업 또는 고른 항목> (<plan 파일:줄>)

**지금 상태**
- 커밋 안 된 변경: <파일별로 무엇이 들어왔는지, 맞는 점 · 고칠 점 평가>
- 깨진 기존 테스트: <테스트 이름 — 실패 이유 (돌려서 확인했는지 여부)>, 없으면 "없음 (<명령>으로 확인)"

**먼저 막힌 것** (있을 때만)
- <F001 · F002 §… 미정 / 용어 없음 / 계약 없음 / VO 없음 / 마이그레이션 없음> → <어느 문서 · 파일에 먼저>

**다음에 쓸 코드**: <단계 이름> — 클래스 <n>개 (쓰는 순서대로)

| # | 클래스 | 종류 | 파일 |
|---|---|---|---|
| 1 | `<이름>` | VO · 모델 · UseCase · 포트 · 핸들러 · 표 · 어댑터 · 리스너 · 테스트 … | `<경로>` |

### 1. `<클래스 이름>` — <종류>
- 파일: `<경로>` (같은 파일의 클래스라도 제목마다 다시 적는다)
- 역할: <한 줄>
- 채울 값: <값 전체를 표로. 일부만 적고 "등"으로 줄이지 않는다>
- 시그니처: (스니펫. 본문 없이, 주석 없이. import 목록 포함)
- 메서드별 동작 규칙: <메서드마다 입력 → 출력. 경계 사례 — 빈 입력, 중복, 모르는 값(→ 어떤 예외 카테고리 · 에러코드), 0 · 음수 · 상한, 순서>
- 지킬 규칙: <이 클래스에 걸리는 CLAUDE.md 규칙, F001 §9 · F002 §9의 불변식 번호>
- 흔한 함정: <틀리기 쉬운 것과 그 증상>
- 근거 문서: <F001 §…, F002 §…, ADR-00NN>
- 테스트: <이 클래스를 확인하는 테스트 클래스(`@DisplayName("…")`) · 케이스(`test("~면 ~다")`) — 입력과 기대값>

### 2. `<클래스 이름>` — …
(모든 클래스를 같은 깊이로. "같은 꼴로" · "위와 같이"로 줄이지 않는다)

**확인 명령**: <예: ./gradlew :services:<svc>-service:spotlessCheck :services:<svc>-service:test (JDK 25)>
**끝난 기준**: <어떤 테스트 · 확인이 통과하면 다음으로 넘어가는지>

**그 다음 클래스** (1~2개, 위와 같은 항목으로)
```

테스트를 짚을 때는 이 저장소의 방식을 따른다: Kotest `FunSpec`과 kotest 단언, 계산은 `kotest-property`, 스펙 클래스에 한국어 `@DisplayName`(용어는 F001), 테스트 이름은 한국어 문장 `test("~면 ~다")`. 표 · 쿼리 · 핸들러는 진짜 PostgreSQL(`TestDatabase`)로 보고, mockk · 손으로 쓴 가짜는 경계 밖의 협력 객체(다른 서비스의 클라이언트 · 메시지 · 저장소 포트)에만 쓴다. 기대값은 구현이 아니라 F001 · F002에서 가져온다. 새 WebAdapter · 포트 · 패키지의 이름 · 경로 · 의존은 `<Svc>ArchitectureTest`가 보므로 따로 테스트를 짚지 않고 돌려서 통과하는지만 적는다.

마지막에 "다 쓰면 리뷰할까요?"처럼 Claude가 도울 수 있는 다음 행동을 **하나만** 제안한다.

## 하지 않는 것
- 파일 생성 · 수정, 구현 본문 작성, plan 체크박스 수정, 커밋
- 설계가 비어 있는데 코드를 짚는 것 (추측으로 경계 · 계약을 정하지 않는다)
- 여러 클래스를 한 제목 · 한 표에 묶어 설명하는 것. **클래스마다 제목 하나**다
- 단계를 여러 개 나열하는 것. 다음 단계는 하나, 그 다음 클래스는 두 개까지만. 개수만 줄이는 것이지 **깊이는 줄이지 않는다** — 고른 단계의 클래스는 전부 값 · 규칙 · 테스트까지 자세하게 적는다
- 업무 흐름의 순서 설명 (→ `/next-step`)
