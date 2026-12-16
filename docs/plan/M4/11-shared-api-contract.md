# M4-11. 공개 API 계약을 `libs/api`의 소스 한 벌로 옮긴다

> 근거: [ADR-0015](../../adr/0015-shared-api-contract-source.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [ADR-0017](../../adr/0017-build-on-homeserver-without-registry.md) · [F001 §2 · §3 · §6](../../design/F001-core-commerce-loop.md). 선행: [M4-06](06-gateway.md)의 조회(단계 1~4).
> 끝나면: 경로 · 헤더 · 에러코드 · 와이어 enum · 값 타입 · 구현된 API의 DTO가 `libs/api/src/commonMain/kotlin` 한 곳에만 있고, 서버 빌드와 `client/` 빌드가 그 소스를 각자 컴파일한다. `client/contract/src`는 비어 있다.

단계마다 두 빌드가 모두 초록이어야 다음으로 간다. 한 단계는 한 PR이다.

```bash
./gradlew build
cd client && ./gradlew clean allTests :web:jsBrowserDistribution
```

코드는 사용자가 옮긴다. 문서는 그 내용이 사실이 되는 단계에서 함께 고친다 (ADR-0015 "옮기는 순서").

## 단계

### 0. 골격 — ADR-0015의 전제를 확인한다

- [ ] 0-1. `:libs:api` 모듈: `commerce.kotlin`, main 소스 폴더 `src/commonMain/kotlin`, test 소스 폴더 `src/commonTest/kotlin`(`kotlin.test`), 의존 없음. `settings.gradle.kts`에 넣는다
- [ ] 0-2. `client/contract`가 `../../libs/api/src/commonMain/kotlin` · `commonTest/kotlin`을 소스 폴더로 더한다 (자기 소스는 아직 그대로 둔다)
- [ ] 0-3. `ApiHeaders` 하나를 `com.gijun.commerce.api.path`로 옮기고 그 테스트를 `commonTest`로 옮긴다. 클라이언트의 import를 고친다
- [ ] 0-4. 콘솔 이미지의 빌드 컨텍스트: `client`와 `libs/api`를 저장소 구조 그대로 담는다. `client/Dockerfile`의 경로, `deploy/docker-compose.yml`의 `console.build.context`, `deploy/deploy.sh`의 "바뀐 파일 → 빌드 대상"(`libs/api/**` → 서비스 전부 + 콘솔), `deploy/deploy-test.sh`
- [ ] 0-5. 문서: `deploy/README.md`의 콘솔 이미지 대목, `client/README.md`의 "`client/`만 떼어서는 빌드되지 않는다", `CLAUDE.md` "모노레포 구조"의 `libs/` · `client/` 줄

확인 (셋 다 되어야 단계 1로 간다. 하나라도 안 되면 멈추고 ADR-0015를 다시 본다):

- [ ] 같은 `ApiHeaders.kt`와 그 테스트가 고치지 않고 세 곳에서 통과한다: 루트 `./gradlew :libs:api:test`(Kotlin 2.4 jvm), `client/`의 `./gradlew :contract:jvmTest :contract:jsNodeTest`(Kotlin 2.5 jvm · js)
- [ ] `kotlin.multiplatform`이 프로젝트 폴더 밖의 소스 폴더를 경고 · 오류 없이 받고, IDE가 저장소 루트로 열어도 `client/`로 열어도 `libs/api`의 소스를 읽고 고친다(자동 완성 · 이동 · 테스트 실행)
- [ ] 콘솔 이미지가 `docker compose build console`로 빌드된다. `bash deploy/deploy-test.sh` 통과. 서버 이미지도 그대로 빌드된다
- [ ] 루트 `./gradlew build`가 `client/`를 건드리지 않고, `client/` 빌드가 루트의 `build-logic` · 버전 카탈로그를 읽지 않는다

### 1. 이름 — 경로 · 쿼리 · 헤더, 와이어 enum, 에러코드

- [ ] 1-1. `ApiPaths` · `AdminApiPaths` · `ApiQuery`를 `libs/api`의 `path`로. 서버 WebAdapter의 매핑 경로가 이 상수를 쓴다
- [ ] 1-2. 와이어 enum을 `libs/api`의 `enums`로, 읽기는 `of(wire: String?): T?`. `catalog`의 `domain/product/enums/ProductStatus` · `ProductSort`, `domain/category/enums/CategoryStatus`를 지우고 도메인이 `libs/api`의 것을 쓴다
- [ ] 1-3. `ErrorCode` 인터페이스를 `libs/api`의 `error`로. `libs/kernel`이 `libs/api`를 `api`로 의존한다
- [ ] 1-4. 서비스별 에러코드 enum을 `libs/api/error`로 (`CatalogErrorCode` …). `CommonErrorCode`를 만들고 `INVALID_REQUEST`를 옮긴다. `GlobalExceptionHandler`의 `INTERNAL_ERROR`가 그것을 쓴다
- [ ] 1-5. 클라이언트: `ApiErrorCode`를 지우고 `ErrorCodes.of(code)`로 바꾼다. `ErrorText`가 새 enum을 받는다. `client/contract/src`의 이름 파일을 지운다
- [ ] 1-6. `ServiceArchitectureSpec`: domain의 허용 import에 `com.gijun.commerce.api.`를 더한다
- [ ] 1-7. 문서: `CLAUDE.md` "공유 모듈 세 개"(넷, 질문 문장, `libs/api` 행, `kernel` 행) · "예외" 절의 에러코드 enum 자리 · 리뷰 체크리스트 6, `client/README.md` 구조 표의 `contract` 행 · "서버 계약 값은 `contract`에만 적는다", ADR-0011의 `contract` 행 · "독립 빌드" 대목 · 결과의 "계약 값이 두 곳에 있다"

확인:

- [ ] `ContractTest`가 `libs/api`의 `commonTest`에 있고 jvm(서버 · 클라이언트) · js에서 통과한다
- [ ] `libs/api`의 테스트가 모든 에러코드 enum의 `code`가 겹치지 않는지 본다
- [ ] 서버에 경로 문자열 · 에러코드 문자열이 남지 않는다: `services/` · `libs/shared`의 main 소스에서 `"/api/` · `"INTERNAL_ERROR"` 검색이 0건
- [ ] `<Svc>ArchitectureTest` 전부 통과, 기존 WebAdapter 테스트가 내는 JSON이 그대로다

### 2. 값 — 값 타입, 넘침 산술, 판매 규칙 값

- [ ] 2-1. `ExactMath`를 `libs/api`로. `Money`의 덧셈 · 곱셈이 `Math.*Exact` 대신 그것을 쓴다
- [ ] 2-2. `libs/contracts/vo`를 `libs/api/vo`로. `libs/contracts`가 `libs/api`를 `api`로 의존한다. 서버의 import를 고친다
- [ ] 2-3. API에 실리는 서비스 값 타입을 `libs/api/vo`로: `ProductName` · `ProductDescription` · `CategoryName` · `PageSize` · `SearchKeyword` · `TrackingNo`. `ProductCursor`는 서비스에 남는다
- [ ] 2-4. 값 타입마다 `companion`의 판정 함수와 상수를 두고 생성자가 그것을 `require`로 부른다
- [ ] 2-5. 판매 규칙 값을 `libs/api`의 `rule`로. 클라이언트의 `CommerceRules.is*`를 값 타입의 판정 함수로 바꾸고 `CommerceRules`를 지운다
- [ ] 2-6. `ServiceArchitectureSpec`: 허용 목록에서 `com.gijun.commerce.contracts.vo.`를 뺀다
- [ ] 2-7. 문서: F001 §3의 값 타입 자리 규칙과 표의 제목, §2 · §3의 `Math.*Exact` 표현("넘치면 `ArithmeticException`"), `CLAUDE.md` "도메인 값 규칙"의 자리 · `Math.multiplyExact` · "서비스 내부 구조"의 domain 의존 · `contracts` 행 · 리뷰 체크리스트 5, M1 계획에서 `libs/contracts/vo`를 가리키는 곳

확인:

- [ ] `CatalogValueTest` 등 값 테스트가 `commonTest`에 있고 js에서도 통과한다 (정규식 · `Long` 넘침 포함)
- [ ] 서버에 `contracts.vo` import가 0건, 클라이언트에 `CommerceRules` 참조가 0건
- [ ] `<Agg>TableTest`(값 타입 왕복)와 이벤트 페이로드의 JSON 테스트가 그대로 통과한다

### 3. 모양 — 구현된 API의 DTO

- [ ] 3-1. `catalog`의 상품 목록 · 상세 · 분류 나무 응답 DTO를 `libs/api`의 `dto/<aggregate>`로. 필드는 원시 타입 · 공유 enum · 공유 DTO, 시각은 ISO-8601 문자열, 애너테이션 없음
- [ ] 3-2. 서버의 매핑을 DTO `companion`에서 `inbound/web/<aggregate>/dto`의 확장 함수로 옮긴다. 쿼리 파라미터 요청 타입은 서비스에 남긴다
- [ ] 3-3. `GatewayCommerceApi`가 `JsonReader`로 읽은 값을 공유 DTO로 옮기고, 그 DTO를 화면 모델로 바꾼다
- [ ] 3-4. 서버 테스트가 만든 응답 본문을 `libs/api`의 테스트 자원으로 두고 클라이언트가 읽는다
- [ ] 3-5. 문서: `CLAUDE.md`의 DTO 매핑(`from()` / `toCommand()`) · 리뷰 체크리스트 7(공개 API도 더하기만), F001 §6의 호환 규칙 한 줄, ADR-0011 결과의 "응답 본문의 모양", [M4 계획](../M4-console.md)의 "단계 06 전에"

확인:

- [ ] `ProductQueryWebAdapterTest`가 내는 JSON을 `GatewayCommerceApi`의 읽기가 받는 테스트가 jvm · js에서 통과한다. DTO의 필드 이름을 바꾸면 이 테스트가 실패한다
- [ ] gateway 모드의 개발 서버에서 분류 → 목록 → 상세가 전과 같이 그려진다 ([M4-06](06-gateway.md) "확인 기준")
- [ ] `catalog`의 `inbound/web/*/dto`에 옮긴 응답 타입의 `data class`가 남지 않는다

이 뒤로 API를 구현하는 단계(M1의 서비스 단계, [M4-06](06-gateway.md)의 5~8)는 DTO를 처음부터 `libs/api`에 만든다.

### 4. 문서 — 남은 것을 맞춘다

- [ ] 4-1. ADR-0015 "결과"의 목록을 문서마다 다시 읽어 빠진 곳을 고친다: ADR-0011, `client/README.md`, `CLAUDE.md`, F001 §2 · §3 · §6, `deploy/README.md`, `.dockerignore` · `client/Dockerfile` · `deploy/deploy.sh`의 설명, M4 계획
- [ ] 4-2. 옮기는 동안 둔 임시 안내를 지운다: `CLAUDE.md` "공유 모듈" 절 머리의 안내 문단, F001 §3 값 타입 문단의 ADR-0015 문장
- [ ] 4-3. 루트 `README.md`의 모듈 설명

확인:

- [ ] 문서에서 `client/contract`를 "서버와의 약속을 옮긴 상수"로, `libs/contracts/vo`를 값 타입의 자리로 적은 곳이 0건
- [ ] `client/contract/src`가 비어 있고 `ContractTest`가 클라이언트 모듈에 남아 있지 않다
- [ ] 두 빌드 초록, `bash deploy/deploy-test.sh` 통과

## 지킬 것

- `libs/api`의 소스는 서버의 Kotlin(낮은 쪽)에 있는 언어 기능 · 표준 라이브러리 공통 API만 쓴다. `java.*` · `kotlin.js.*` · `kotlinx.*` · 애너테이션(직렬화)을 쓰지 않는다.
- `libs/api`를 고친 커밋은 두 빌드를 모두 돌린다. 루트 빌드만으로는 js에서 깨지는 코드가 드러나지 않는다.
- 계약의 정본은 F001이다. 옮기면서 이름 · 값 · 모양을 바꾸지 않는다. 바꿀 것이 보이면 F001을 먼저 고치는 다른 일로 뗀다.
- 배포는 서버가 먼저다. 필드를 더한 DTO를 읽는 콘솔이 옛 서버를 만나면 `GATEWAY_BROKEN_REPLY`다.
- `libs/api`가 바뀐 커밋은 서비스 전부와 콘솔이 배포 대상이다. 단계 0의 배포는 Jenkins 잡으로 확인한다.
