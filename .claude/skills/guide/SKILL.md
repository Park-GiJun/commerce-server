---
name: guide
description: commerce-server 에서 사용자가 구현할 기능의 코드 로직 가이드를 준다. 관련 설계 문서(F001 · ADR · 현재 M 단계)와 기존 코드를 읽고, 어느 서비스 · 레이어 · 파일에 무엇을 둘지, 포트 · 핸들러 · 트랜잭션 · 이벤트 흐름, 지켜야 할 불변식, 의사코드와 테스트 관점을 단계별로 제시한다. 코드는 쓰지 않는다.
argument-hint: <구현할 기능 (예: "order.placed 받아 재고 예약", "상품 공개 API")>
allowed-tools: Read, Grep, Glob
---

# /guide: 기능 구현 로직 가이드

사용자가 구현할 기능: **$ARGUMENTS**

이 명령은 **읽기 전용 설계 가이드**다. CLAUDE.md의 "코드는 사용자가 쓴다"를 따른다.

- 파일을 만들거나 고치지 않는다. Write · Edit · Bash로 저장소를 바꾸지 않는다.
- 프로덕션 코드를 통째로 쓰지 않는다. 시그니처 · 표 정의 한 줄 · 쿼리 조건처럼 **설명에 필요한 짧은 스니펫**(대략 10줄 이하)만 쓴다. 나머지는 의사코드로 쓴다.
- 인자가 비어 있으면 무엇을 구현할지 한 줄로 묻고 멈춘다.

## 1. 읽기 (가이드 전에 반드시)

추측으로 답하지 않는다. 아래를 읽고 근거가 된 문서 절 · 파일 경로를 답에 붙인다.

1. `CLAUDE.md`: 규칙 1(상태 변경은 Kafka), 규칙 2(불변식), Kafka 규칙, 리액티브 규칙, 도메인 값 규칙, 서비스 내부 구조, 리뷰 체크리스트.
2. `docs/design/F001-core-commerce-loop.md`에서 기능에 닿는 절: §2 판매 규칙, §3 용어(이름을 지을 때), §4 경계, §5 데이터(표), §6 API, §7 이벤트 계약(토픽 · 키 · `eventId` 규칙), §8 흐름, §9 불변식, §12 M2로 미룬 것.
3. `docs/adr/`에서 관련 ADR (경계 · 소유 0003, JWT 0004, outbox 0005, API 버전 0006, 마이그레이션 0007, 토픽 접두사 0008, replica 0010).
4. `docs/plan/`: 진행 중인 마일스톤 파일(`M<n>-*.md`)의 단계 표에서 이 기능이 속한 단계를 찾고, 단계 파일 `docs/plan/M<n>/<NN>-*.md`가 있으면 체크리스트와 "먼저 정할 설계"를 읽는다.
5. 기존 코드: 해당 서비스 `services/<svc>-service/src/main/kotlin/com/gijun/commerce/<svc>/`에 이미 있는 것(표 · 포트 · 핸들러 · VO · 에러코드), `libs/contracts`(VO · `CommerceTopics` · 페이로드 · `EventIds`), `libs/shared`(`TransactionPort`, outbox, `ProcessedEventPersistencePort`, `ConstraintViolations`), `infra/db/<svc>/V*.sql`. 비슷한 것이 이미 구현돼 있으면 그 파일을 본보기로 가리킨다.

## 2. 답의 형식

아래 순서로, 각 절은 짧게. 해당 없는 절은 "해당 없음" 한 줄로 둔다.

### 0. 먼저 문서를 고칠 것
코드보다 문서가 먼저인 결정이 있으면 **맨 먼저** 짚는다. 예:
- F001에 없는 표 · 컬럼 · API · 이벤트 · 토픽 · 용어가 필요하다 → F001 해당 절 수정 제안
- 서비스 경계 · 데이터 소유 · 메시지 계약을 바꾼다 → ADR 필요
- F001 §12(M2로 미룬 것)에 닿거나 F001 · ADR이 정하지 않은 것이다 → 무엇을 정해야 하는지와 선택지 · 추천
- 기능이 현재 단계 범위 밖이다 → 어느 단계 것인지

문서와 CLAUDE.md가 어긋나면 고르지 말고 어긋난 곳을 보여 주고 사용자에게 묻는다.

### 1. 어디에 무엇을 두나
서비스 · 레이어(domain / application / infrastructure)별 표로, **파일 경로와 이름**을 적는다. CLAUDE.md 명명 규칙을 지킨다.

| 레이어 | 경로 (`com.gijun.commerce.<svc>/` 아래) | 이름 규칙 |
|---|---|---|
| domain | `domain/<agg>/{model, vo, enums, service, exception}` | `<Name>Model`, 서비스 안 VO는 `@JvmInline value class`, 계산은 순수 함수 |
| 에러코드 | `shared/domain/exception/<Svc>ErrorCode.kt` | 예외는 kernel `DomainException` 카테고리 상속 |
| application | `application/dto/{command,query,result}`, `handler/<Agg>CommandHandler` · `<Agg>QueryHandler`, `port/inbound/<Agg>CommandUseCases` · `<Agg>QueryUseCases` | 1 UseCase = 1 메서드, 전부 일반 `fun` |
| outbound 포트 | `application/port/outbound/{persistence,message,cache,client,storage,security}/` | 접미사 `Persistence` · `Message` · `Cache` · `Client` · `Storage` · `Security` |
| web | `infrastructure/adapter/inbound/web/<agg>/<Agg>[Admin\|Internal]{Command\|Query}WebAdapter` + `dto/` | admin은 `/api/admin`, internal은 `/internal`(조회만), DTO `from()` · `toCommand()` |
| message | `infrastructure/adapter/inbound/message/` | 일반 함수, 받은 스레드에서 끝까지 처리, `AckMode.MANUAL` |
| persistence | `infrastructure/adapter/outbound/persistence/<agg>/<Agg>Table` · `<Agg>PersistencePortAdapters` | `object : Table("…")`, `toModel` · `assign` 같은 곳 |
| 마이그레이션 | `infra/db/<svc>/V<n>__<name>.sql` | 기존 V 파일은 고치지 않고 새 번호 |
| 계약 | `libs/contracts`: `CommerceTopics`, `<Event>V<N>`, `EventIds`, 공유 VO | 두 서비스 사이의 약속만 |

새로 만드는 것과 이미 있어서 고치는 것을 구분해 적는다.

### 2. 흐름
진입점부터 끝까지 순서대로:
- 진입: HTTP(어느 경로, 어느 WebAdapter) 또는 Kafka(어느 토픽, 컨슈머 그룹 `commerce-<svc>-service`)
- 핸들러가 여는 트랜잭션: `write { }` / `read { }` / `query { }` 중 무엇을, 왜 (QueryHandler 조회 API만 `query`, 명령 안 조회 · 쓰고 바로 읽기는 `read`)
- 호출하는 포트와 순서
- 다른 서비스 상태를 바꾸면 **outbox**에 같은 트랜잭션으로 적는 이벤트: 토픽 `commerce.<context>.<subject>.<event>.v<N>`, 파티션 키, `eventId` 규칙(F001 §7)
- 소비자라면 멱등: `processed_event` 기록이 도메인 변경과 같은 트랜잭션인지, 중복이 PK · UNIQUE로 흡수되는지
- 서비스 간 조회가 필요하면 `@FeignClient(name = "<svc>-service")` 조회 클라이언트(`/internal/**`, `@GetMapping`만, timeout 명시, fallback 없음, ADR-0019). 쓰기 HTTP는 없다

필요하면 작은 시퀀스(텍스트 화살표)로 그린다.

### 3. 지킬 규칙
- 규칙 1(상태 변경은 Kafka)에 닿는 지점
- 정합성 불변식은 **CLAUDE.md 규칙 2 / F001 §9의 번호**로 적고, 이 기능에서 어디서 어떻게 지키는지(조건부 UPDATE, CHECK 제약, 상태 전이 검사, `Clock` 주입 …) 한 줄씩
- 리뷰 체크리스트 중 이 기능에서 걸리기 쉬운 항목

### 4. 로직 (의사코드)
핸들러 · 도메인 함수 단위로 의사코드를 쓴다. 분기마다 어떤 예외 카테고리(`Validation` · `NotFound` · `Conflict` · `Unprocessable` …)와 에러코드를 던지는지 적는다. 순수 계산(금액 · 판정 · 시한)은 도메인으로 빼라고 짚는다.

### 5. 테스트 관점
- 순수 함수 · VO 단위 테스트: 경계값과 거절 사례
- 표를 만들거나 바꾸면 `<Agg>TableTest`(embedded-postgres 왕복), 제약 위반은 `ConstraintViolations.nameOf(e)`로 판별
- 핸들러: 같은 이벤트 두 번 → 수량 · 상태 · outbox 행 수 그대로
- `<Svc>ArchitectureTest`(Konsist)가 잡을 이름 · 경로 · 의존 규칙
- 계약을 바꾸면 스냅샷 테스트, `CommerceTopics`를 바꾸면 `./gradlew :libs:contracts:generateTopics`와 `TopicsFileTest`

### 6. 순서 제안
사용자가 손댈 순서를 번호 목록으로 (보통 문서 → 마이그레이션 · 표 · 표 테스트 → VO · 도메인 · 단위 테스트 → 포트 · 핸들러 → 어댑터 → 통합 확인). 진행 기록은 단계 파일에 적으라고만 말하고, 직접 적지 않는다.

## 3. 끝맺음

마지막에 "모르는 것 · 가정한 것"을 짧게 적는다. 읽은 문서로 확정되지 않은 부분은 가정이라고 밝힌다. 사용자가 원하면 다음 메시지에서 특정 절을 더 깊게 다룬다.
