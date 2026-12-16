# ADR-0015. 공개 API 계약은 `libs/api`의 순수 Kotlin 소스 한 벌이고, 서버 빌드와 클라이언트 빌드가 같은 소스를 각자 컴파일한다

- 상태: Accepted · 2026-12-09
- 관련: [F001 §3 · §6](../design/F001-core-commerce-loop.md), [ADR-0001](0001-inherit-trading-server-skeleton.md)(버전 정책), [ADR-0003](0003-order-saga-and-data-ownership.md), [ADR-0006](0006-api-version-by-header.md), [ADR-0011](0011-console-client-kmp-compose-html.md)(이 결정이 그 `contract` 모듈과 "계약 값이 두 곳에 있다"는 결과를 바꾼다), [ADR-0017](0017-build-on-homeserver-without-registry.md)(이미지 빌드 컨텍스트), `CLAUDE.md` "공유 모듈 세 개", [M4-11](../plan/M4/11-shared-api-contract.md)(옮기는 순서의 진행)

## 맥락
- 서버와 콘솔은 둘 다 Kotlin이고, 둘 사이를 오가는 것(경로 · 헤더 · 에러코드 · enum 이름 · 값의 형식 · 요청과 응답의 모양)은 뜻이 하나다. 그런데 코드는 두 벌이다.
  - 서버: `libs/contracts`의 값 타입(`Money` · `ProductId` · `CategoryId` · `ImageUrl`), 서비스의 에러코드 enum(`CatalogErrorCode`), 서비스 도메인의 enum(`ProductStatus` · `CategoryStatus` · `ProductSort`)과 값 타입(`ProductName` · `PageSize` …), 프레임워크 오류 코드(`libs/shared`의 `GlobalExceptionHandler`가 문자열 `INTERNAL_ERROR`와 `HttpStatus`의 이름으로 낸다), WebAdapter 매핑의 경로 문자열(`"/api/products"`), `inbound/web/<aggregate>/dto`의 요청 · 응답 DTO.
  - 클라이언트: `client/contract`(파일 17개, 450줄)의 `ApiPaths` · `AdminApiPaths` · `ApiQuery` · `ApiHeaders`, `ApiErrorCode`(31개), 와이어 enum 열 몇 개, `CommerceRules`(판매 규칙 값, ID 형식, 길이 규칙)와 `client/core`의 화면 모델.
- 두 벌을 맞추는 것은 사람이다. ADR-0011은 `contract`를 "F001과 같은 이름 · 같은 철자"로 적게 했고, `ContractTest`는 클라이언트 안에서 자기 상수를 문자열과 견줄 뿐 서버 코드와 견주지 않는다.
- 같은 규칙이 이미 두 번 적혀 있다: 상품 ID 정규식(`ProductId`와 `CommerceRules.PRODUCT_ID`), 이미지 주소 규칙(`ImageUrl`과 `CommerceRules.isImageUrl`), 상품 이름 길이(`ProductName.MAX_LENGTH`와 `PRODUCT_NAME_MAX_LENGTH`), 페이지 크기(`PageSize`와 `PAGE_SIZE_*`), 정렬(`ProductSort` 둘), 넘침을 보는 덧셈(`Math.addExact`와 `ExactMath`).
- ADR-0011은 "`libs/contracts`를 KMP로 바꿔 공유한다"를 대안으로 보고 버렸다. 까닭은 셋이었다: 백엔드 모듈이 KMP 플러그인과 Jackson 분리를 떠안는다, 두 빌드를 잇는 복합 빌드가 필요하다, 클라이언트가 쓰는 계약이 작아 다시 적는 비용이 작다. 그 뒤로 달라진 것이 있다.
  - 콘솔이 gateway에 붙기 시작했다. `GatewayCommerceApi`가 상품 목록 · 상세 · 분류를 서버에서 읽고, 응답의 필드 이름을 문자열 키로 다시 적는다(`"productId"` · `"nextCursor"` …). 아직 붙지 않은 나머지 메서드 스물넷이 같은 길을 간다.
  - 다시 적는 양이 "경로 · 에러코드 · enum 이름 정도"를 넘었다. 값의 규칙과 응답의 모양까지 두 벌이 된다.
- 그대로 합칠 수는 없다. 코드에서 확인한 걸림돌이다.
  - `libs/contracts`는 JVM 모듈이고 Jackson에 의존한다. `ContractJson`이 Jackson 3을, `EventEnvelope`가 `java.time.Instant`를 쓴다. 값 타입 넷은 순수 Kotlin이고 `Money.plus`의 `Math.addExact`만 JVM 것이다.
  - `libs/kernel`의 `ErrorCode`는 순수 Kotlin 인터페이스지만 `DomainException`(→ `RuntimeException`)과 같은 JVM 모듈에 있다.
  - 서버의 응답 DTO는 필드가 원시 타입(`String` · `Long`)이고 값 타입을 `from()`에서 푼다. 다만 `from()`이 application의 결과 타입을 받고, 시각 필드가 `java.time.Instant`다.
  - 두 빌드는 따로다. 서버는 Kotlin 2.4.21(Boot 4.2.0 BOM이 관리하는 값, ADR-0001)과 `build-logic`의 `kotlin.jvm` 플러그인, 클라이언트는 Kotlin 2.5.0과 `kotlin.multiplatform` 플러그인, 자기 wrapper · 버전 카탈로그를 쓴다 (ADR-0011).
  - 이미지 빌드 컨텍스트도 따로다. 서버 이미지는 루트 `.dockerignore`가 `build-logic` · `gradle` · `libs` · `platform` · `services`만 보내고, 콘솔 이미지는 `git archive HEAD:client`만 받는다 (ADR-0017).
  - 직렬화가 다르다. 서버는 Jackson 3이 리플렉션으로 쓰고, 클라이언트의 gateway 경로는 자체 `JsonReader`가 `Map`으로 읽어 손으로 옮긴다. `kotlinx.serialization`은 `demo` 모듈이 더미 상태를 저장할 때만 쓴다.
- 서버와 콘솔은 따로 배포된다 (`deploy.sh`가 바뀐 모듈만 빌드한다). 같은 소스로 컴파일해도 떠 있는 서버와 떠 있는 콘솔의 버전은 어긋날 수 있다.

## 결정

### 무엇이 같은 코드인가
- **같은 코드로 두는 것은 서버와 화면 사이를 오가는 것뿐이다.** "client와 server가 같은 object"가 아니라 "둘 사이의 약속이 같은 object"다.

| 구분 | 내용 | 두는 곳 |
|---|---|---|
| 공유한다 | 공개 · 관리자 API의 경로, 쿼리 이름, 헤더 이름 (F001 §6) | `libs/api` |
| 공유한다 | 에러코드 (`error.code`에 실리는 이름) | `libs/api` |
| 공유한다 | 와이어 enum: 요청 · 응답에 이름 그대로 실리는 enum (`OrderStatus` · `ProductStatus` · `ProductSort` …) | `libs/api` |
| 공유한다 | 값의 규칙: 요청 · 응답에 실리는 값의 형식 · 길이 · 범위를 가진 값 타입 (`ProductId` · `Money` · `ProductName` · `PageSize` …), 화면이 미리 보여 주는 판매 규칙 값 (배송비 · 무료 배송 기준 · 장바구니 한도 · 결제 시한, F001 §2) | `libs/api` |
| 공유한다 | 공개 · 관리자 API의 요청 본문과 응답의 모양 (DTO) | `libs/api` |
| 공유하지 않는다 | 이벤트 계약: `CommerceTopics` · `EventEnvelope` · 페이로드 · `EventIds` · `ContractJson`. 서비스끼리의 약속이다 | `libs/contracts` |
| 공유하지 않는다 | `/internal/**` 조회의 경로와 응답. 서비스끼리의 약속이다 | 서비스 |
| 공유하지 않는다 | 서버의 도메인 모델(`<Name>Model`), application의 커맨드 · 결과, 표 정의, `DomainException` 카테고리와 HTTP status 매핑 | 서비스 · `libs/kernel` · `libs/shared` |
| 공유하지 않는다 | 클라이언트의 화면 모델, 라우트, 포맷, 라벨 · 문구, `CommerceApi` 포트 | `client/core` |
| 공유하지 않는다 | 계산 함수(금액 · 배송비 · 결제 시한 판정). 서버는 도메인 서비스가, 클라이언트는 `core/rule`과 더미가 각자 가진다 | 각자 |

- **F001이 정본인 것은 그대로다.** `libs/api`의 값은 F001과 같은 이름 · 같은 철자이고, F001에 없는 값은 넣지 않는다. 계약이 바뀌면 F001을 먼저 고친다.

### 모듈: `libs/api`
- **이름은 `libs/api`(Gradle `:libs:api`), 패키지 루트는 `com.gijun.commerce.api`다.** 하위 패키지는 `path`(경로 · 쿼리 · 헤더) · `error` · `enums` · `vo` · `rule`(판매 규칙 값) · `dto/<aggregate>`.
- **`api-gateway`와 다른 것이다.** `libs/api`는 계약의 소스이고 실행되지 않는다. `platform/api-gateway`(패키지 `apigateway`)는 진입점 앱이다. 문서와 대화에서 "api 모듈"은 `libs/api`를, "gateway"는 `api-gateway`를 가리킨다.
- **소스는 `libs/api/src/commonMain/kotlin` 한 벌이고, 테스트는 `libs/api/src/commonTest/kotlin`(`kotlin.test`)이다.**
- **의존이 없다.** Kotlin 표준 라이브러리의 공통 API만 쓴다. `java.*` · `kotlin.js.*` · `kotlinx.*` · Spring · Jackson · 직렬화 애너테이션을 쓰지 않는다. `@JvmInline`은 공통 표준 라이브러리에 있으므로 쓴다.
- **넣지 않는 것**: 이벤트 계약, 도메인 모델, 화면 모델, 라벨 · 문구, I/O. `libs/kernel` · `libs/contracts` · `libs/shared`에 의존하지 않는다.

### 두 빌드가 같은 소스를 각자 컴파일한다
- **서버 빌드**: `:libs:api`는 `commerce.kotlin`을 쓰는 보통의 JVM 모듈이다. main 소스 폴더를 `src/commonMain/kotlin`으로, test 소스 폴더를 `src/commonTest/kotlin`으로 잡는다. `build-logic`에 KMP 플러그인을 넣지 않는다.
- **클라이언트 빌드**: `client/contract` 모듈이 남고(타깃 js · jvm 그대로), 자기 소스 대신 `../../libs/api/src/commonMain/kotlin` · `commonTest/kotlin`을 소스 폴더로 잡는다. `client/contract/src`는 비운다. `core` · `demo` · `web`의 의존(`web` → `demo` → `core` → `contract`)은 그대로다.
- **복합 빌드(`includeBuild`)로 잇지 않고 산출물을 주고받지 않는다.** 공유하는 것은 소스 폴더 하나다. 서버 빌드는 클라이언트 빌드를 모르고, 클라이언트 빌드는 서버의 `build-logic` · 버전 카탈로그 · JDK 툴체인을 모른다.
- **ADR-0011의 독립 빌드는 이렇게 남는다**: `client/`는 자기 `settings.gradle.kts` · wrapper · `gradle/libs.versions.toml`을 가진 빌드이고 루트 `./gradlew build`는 `client/`를 빌드하지 않는다. 달라지는 것은 하나다: `client/contract`의 소스가 `client/` 밖(`libs/api`)에 있다.
- **콘솔 이미지의 빌드 컨텍스트에 `libs/api`를 더한다.** `git archive HEAD:client` 대신 `client`와 `libs/api` 두 경로를 저장소 구조 그대로 담고, `client/Dockerfile`의 경로를 거기에 맞춘다. `deploy.sh`가 바뀐 파일로 빌드 대상을 고를 때 `libs/api/**`는 서비스 전부와 콘솔을 함께 고른다. 서버 이미지 쪽은 `.dockerignore`가 이미 `libs`를 보낸다.

### Kotlin 버전
- **두 빌드의 Kotlin 버전을 맞추지 않는다.** 서버는 Boot BOM의 값을 따르고(ADR-0001), 클라이언트는 자기 카탈로그의 값을 따른다(ADR-0011).
- **`libs/api`의 소스는 두 컴파일러에서 모두 컴파일되는 Kotlin으로 쓴다.** 언어 기능과 표준 라이브러리 API는 둘 중 낮은 버전(지금은 서버의 2.4)에 있는 것만 쓴다. 산출물을 주고받지 않으므로 메타데이터 · klib · 표준 라이브러리의 버전 호환을 따질 일이 없다.

### 공유 모듈은 넷이 된다
- `CLAUDE.md`의 "공유 모듈 세 개"는 넷이 된다. 넣기 전에 따지는 질문에 하나가 더해진다: **"서비스와 화면 사이의 약속인가(`api`), 서비스끼리의 약속인가(`contracts`), 한 서비스의 사정인가(그 서비스)."**

| 모듈 | 달라지는 점 |
|---|---|
| `libs/api` | 새 모듈. 위의 "공유한다"를 담는다. 의존 없음 |
| `libs/kernel` | `libs/api`에만 의존한다(`api`로 다시 내보낸다). `ErrorCode` 인터페이스는 `libs/api`로 옮기고, `DomainException` 카테고리는 여기 남는다 |
| `libs/contracts` | 이벤트 계약만 남는다(`CommerceTopics` · envelope · 페이로드 · `EventIds` · `ContractJson`). 값 타입(`vo`)은 `libs/api`로 옮기고 `libs/api`를 `api`로 다시 내보낸다. JVM · Jackson 그대로다 |
| `libs/shared` | 그대로. `GlobalExceptionHandler`의 `INTERNAL_ERROR` 문자열은 `libs/api`의 `CommonErrorCode`를 쓴다 |

- **domain 패키지는 `libs/api`를 import해도 된다.** `ServiceArchitectureSpec`의 허용 목록에서 `com.gijun.commerce.contracts.vo.`가 `com.gijun.commerce.api.`로 바뀐다. 이벤트 계약(`contracts`)을 domain이 import하지 않는 것은 그대로다.
- **값 타입의 자리 규칙(F001 §3)이 바뀐다.** 지금은 "여러 서비스가 쓰면 `libs/contracts/vo`, 한 서비스만 쓰면 `domain/<agg>/vo`"다. 바뀐 규칙은 "**공개 · 관리자 API의 요청 · 응답이나 이벤트에 실리는 값은 `libs/api/vo`, 서비스 안에서만 도는 값은 `domain/<agg>/vo`**"다. `ProductName` · `ProductDescription` · `CategoryName` · `PageSize` · `SearchKeyword` · `TrackingNo`는 `libs/api/vo`로 가고, `ProductCursor`처럼 밖에서 뜻을 모르는 값은 서비스에 남는다.
- **값 타입은 규칙을 판정 함수와 생성자 둘로 낸다.** `companion`의 판정 함수(예: `ProductName.isValid(trimmed): Boolean`)와 상수(`MAX_LENGTH`)가 규칙이고, 생성자는 그 판정을 `require`로 부른다. 서버는 생성자를 쓰고, 화면의 폼 검증은 판정 함수를 쓴다. 클라이언트의 `CommerceRules.is*`는 이 판정 함수로 대체된다.
- **넘침을 보는 산술은 `libs/api`에 공통 코드로 둔다.** `Money`의 덧셈 · 곱셈은 `Math.*Exact` 대신 클라이언트의 `ExactMath`와 같은 구현을 쓴다. F001 §2 · §3의 "안에서 `Math.multiplyExact`"는 "넘치면 `ArithmeticException`"으로 고쳐 적는다.

### 에러코드
- **`ErrorCode` 인터페이스(`val code: String`)를 `libs/api`로 옮긴다.** `libs/kernel`의 `DomainException`은 그것을 받는다.
- **서비스별 에러코드 enum은 그대로 서비스마다 하나이고, 자리만 `libs/api/error`다** (`CatalogErrorCode` · `OrderErrorCode` …). HTTP status를 enum에 넣지 않는 것, status는 예외 카테고리가 정하는 것은 그대로다.
- **어느 서비스나 내는 코드는 `CommonErrorCode`다** (`INVALID_REQUEST` · `INTERNAL_ERROR`와 F001 §6이 이름을 적은 프레임워크 오류 `BAD_REQUEST` · `NOT_FOUND` · `METHOD_NOT_ALLOWED`). `INVALID_REQUEST`는 지금 `CatalogErrorCode`에 있지만 모든 서비스가 내므로 여기로 옮긴다. `GlobalExceptionHandler`는 4xx 프레임워크 오류의 코드를 `HttpStatus`의 이름으로 만들므로 이 enum에 없는 코드도 나올 수 있고, 클라이언트는 그것을 모르는 코드로 받는다.
- **한 code 문자열은 한 enum에만 있다.** `libs/api`의 테스트가 모든 에러코드 enum의 `code`가 겹치지 않는지 본다. 클라이언트의 `ApiErrorCode.of(code)`는 모든 enum에서 찾는 `ErrorCodes.of(code): ErrorCode?`가 된다.

### 와이어 enum
- **와이어에 이름 그대로 실리는 enum은 `libs/api/enums`의 것 하나를 서버 도메인도 쓴다.** `catalog`의 `domain/product/enums/ProductStatus` · `ProductSort`, `domain/category/enums/CategoryStatus`는 없어진다. 도메인이 밖에 내지 않는 상태를 가져야 하면 그때 도메인 enum을 따로 두고 DTO 매핑에서 옮긴다.
- **읽는 함수는 `of(wire: String?): T?` 하나다.** 모르는 이름은 `null`이다. 서버는 요청을 읽을 때 `null`을 400으로 바꾸고(`requestValue`), 클라이언트는 `null`을 "모르는 값"으로 그린다.

### 요청 · 응답 DTO
- **공유 DTO는 필드만 가진 `data class`다.** 필드는 원시 타입(`String` · `Long` · `Int` · `Boolean`), `libs/api`의 enum, 다른 공유 DTO, 그 `List`와 nullable이다. 값 타입은 싣지 않고 감싼 값으로 싣는다 (지금 서버 DTO와 같다). 그래서 value class가 양쪽에서 어떻게 직렬화되는지를 따질 일이 없다.
- **시각 필드는 ISO-8601 UTC 문자열(`String`)이다.** `java.time.Instant`는 공통 코드에 없다. 서버는 매핑에서 `Instant`를 문자열로 바꾸고 클라이언트는 읽어서 epoch millis로 바꾼다.
- **애너테이션을 달지 않는다.** 서버는 Jackson이 지금처럼 `data class`를 쓴다. 클라이언트는 `core/gateway`가 `JsonReader`로 읽은 값을 공유 DTO로 옮기고, 그 DTO를 화면 모델로 바꾼다.
- **매핑은 DTO 바깥에 둔다.** 공유 DTO는 application의 타입을 모르므로 `companion`의 `from()` · `toCommand()`를 가질 수 없다. 서버는 `inbound/web/<aggregate>/dto`에 확장 함수(`ProductResult.toSummaryResponse()` · `ProductRequest.toQuery()`)를 둔다. 쿼리 파라미터를 받는 서버 전용 요청 타입(`ProductSearchRequest`)은 서비스에 남는다. `CLAUDE.md`의 "매핑은 DTO companion의 `from()`"은 이렇게 바뀐다.
- **응답 껍데기(`data` · `error{code, message}`)는 공유하지 않는다.** 서버의 `ApiResponse<T>`는 `libs/shared`에 남고, 클라이언트는 껍데기의 키 둘만 읽는다.
- **DTO는 서비스의 API가 구현될 때 함께 `libs/api`에 만든다.** 아직 구현되지 않은 API의 DTO를 미리 만들지 않는다. F001 §6이 응답의 요지만 정했으므로(ADR-0011 결과), 모양은 서버가 구현하면서 정하고 클라이언트의 화면 모델은 gateway 구현에서 그 DTO에 맞춘다.

### 호환
- **같은 소스를 써도 배포는 따로다.** 공개 API에도 이벤트 계약과 같은 규칙을 둔다: 필드와 enum 값은 더하기만 한다. 삭제 · 의미 변경은 `X-API-Version`의 새 버전이고(ADR-0006), 새 모양은 `<Name>V2` DTO로 따로 둔다.
- **읽는 쪽은 모르는 것을 견딘다.** 클라이언트는 모르는 필드를 버리고, 모르는 enum 이름 · 에러코드는 `null`로 받는다. 새 필수 필드를 읽는 콘솔이 옛 서버를 만나면 그 응답은 `GATEWAY_BROKEN_REPLY`다. 그래서 필드를 더하는 배포는 서버가 먼저다.

### 옮기는 순서
단계마다 두 빌드가 모두 초록이어야 다음으로 간다. 확인 명령은 루트 `./gradlew build`와 `client/`의 `./gradlew allTests`다. 단계별 할 일과 진행은 [M4-11](../plan/M4/11-shared-api-contract.md)에 둔다.

| 단계 | 옮기는 것 | 확인 |
|---|---|---|
| 0. 골격 | `:libs:api` 모듈, `client/contract`의 소스 폴더 연결, 콘솔 이미지 컨텍스트 · `deploy.sh`. `ApiHeaders` 하나만 옮겨 본다 | 두 빌드의 컴파일 · 테스트, 서버 · 콘솔 이미지 빌드(`deploy-test.sh` 포함), IDE가 두 빌드에서 소스를 읽는지 |
| 1. 이름 | 경로 · 쿼리 · 헤더, 와이어 enum, 에러코드. 서버의 WebAdapter 매핑 · `GlobalExceptionHandler` · `catalog`의 enum이 이것을 쓴다 | `ContractTest`가 `libs/api`의 `commonTest`로 옮겨져 jvm(서버 · 클라이언트) · js에서 돈다. `client/contract/src`가 비고, 서버에 경로 문자열 · 에러코드 문자열이 남지 않는다 |
| 2. 값 | `libs/contracts/vo`와 서비스의 API 값 타입을 `libs/api/vo`로, `ExactMath`, 판매 규칙 값. `CommerceRules.is*`를 값 타입의 판정 함수로 바꾼다 | `CatalogValueTest` 등 값 테스트가 `commonTest`로 옮겨져 js에서도 돈다. `ServiceArchitectureSpec` 허용 목록, F001 §3 갱신 |
| 3. 모양 | 구현된 API부터 DTO를 옮긴다. 처음은 `catalog`의 상품 목록 · 상세 · 분류 나무. 그 뒤로는 API를 구현하는 단계가 DTO를 `libs/api`에 만든다 | `ProductQueryWebAdapterTest`가 내는 JSON을 `GatewayCommerceApi`의 읽기가 받는 테스트(서버 테스트가 만든 본문을 `libs/api`의 테스트 자원으로 두고 클라이언트가 읽는다) |
| 4. 문서 | ADR-0011, `client/README.md`, `CLAUDE.md`, F001 §2 · §3, `deploy/README.md`, M4 계획 | 아래 "결과"의 목록 |

- **단계 0은 이 결정의 전제를 확인하는 단계다.** 아래 셋은 문서와 코드를 읽어 판단한 것이고 돌려서 확인한 것이 아니다. 단계 0이 `ApiHeaders` 하나로 확인한다.
  - 같은 소스 파일이 서버의 Kotlin 2.4(jvm)와 클라이언트의 Kotlin 2.5(jvm · js)에서 고치지 않고 컴파일되고, 같은 `commonTest`가 세 곳에서 통과한다.
  - `kotlin.multiplatform`의 `commonMain` · `commonTest`가 프로젝트 폴더 밖(`../../libs/api/src/...`)의 소스 폴더를 받고, IDE가 두 빌드 어느 쪽으로 열어도 그 소스를 읽고 고친다.
  - 콘솔 이미지의 빌드 컨텍스트에 `client`와 `libs/api`를 저장소 구조 그대로 담아 빌드된다 (홈서버의 `docker compose build`, ADR-0017).
- **셋 중 하나라도 안 되면 단계 1로 가지 않고 이 ADR을 다시 본다** ("되돌리는 조건").
- **문서는 그 내용이 사실이 되는 단계에서 고친다.** 없는 모듈을 있는 것처럼 적지 않는다. 단계 4는 남은 문서를 맞추고 "결과"의 목록을 끝까지 확인하는 단계다.

## 대안
- **지금처럼 두 벌로 두고 대조 테스트를 더한다**: 빌드를 건드리지 않는다. 클라이언트의 jvm 테스트가 서버 소스나 산출물에서 이름을 읽어 견주면 철자 어긋남은 잡는다. 대신 견주려면 어차피 한 빌드가 다른 쪽의 파일을 읽어야 하고(소스를 공유하는 것과 같은 결합이다), 규칙(정규식 · 길이 · 넘침 산술)과 응답의 모양은 이름을 견주는 것으로 잡히지 않는다. 고칠 때 두 곳을 고치는 일도 그대로다.
- **OpenAPI 같은 스키마를 정본으로 두고 양쪽 코드를 생성한다**: 언어가 달라도 되고 문서가 함께 나온다. 대신 양쪽이 이미 같은 언어라 생성기가 풀어 주는 문제가 없고, 생성기 · 템플릿 · 생성물 관리가 더해진다. 값의 규칙(정규식은 되지만 trim · 넘침 · 조합 규칙은 안 된다)과 판정 함수는 스키마에 담기지 않아 다시 두 벌이 된다. Kotlin Multiplatform용 생성물이 지금의 Kotlin 버전 · 자체 `JsonReader`와 맞는지는 확인하지 못했다.
- **`libs/contracts`를 KMP 모듈로 바꾸고 복합 빌드로 잇는다** (ADR-0011이 버린 대안): 한 번 컴파일한 산출물을 양쪽이 쓴다. 대신 서버 빌드 트리에 KMP 플러그인과 두 번째 Kotlin 버전이 들어온다. 공유 모듈을 어느 Kotlin으로 컴파일하든 다른 쪽이 그 산출물을 읽어야 하는데, Kotlin 2.4 컴파일러가 2.5로 만든 JVM 산출물을 읽는지, Boot BOM이 2.4로 고정한 표준 라이브러리 위에서 그 산출물이 도는지, 한 빌드 트리에서 서로 다른 버전의 Kotlin Gradle 플러그인이 함께 도는지는 확인하지 못했다. 이미지 빌드 컨텍스트는 양쪽 다 바뀐다.
- **공유 모듈을 Gitea Maven 레지스트리에 발행하고 양쪽이 버전으로 받는다**: 빌드가 서로를 전혀 모른다. 대신 계약을 고치는 일이 "발행 → 양쪽 버전 올리기" 세 커밋이 되고, 한 커밋에서 계약과 양쪽 사용처를 함께 고칠 수 없다. 저장소가 하나인 이점을 버린다.
- **소스를 `client/contract`에 두고 서버가 그 폴더를 읽는다**: 클라이언트 빌드와 콘솔 이미지 컨텍스트가 하나도 바뀌지 않고, 서버 쪽은 `.dockerignore`에 한 줄만 더한다. 대신 서버의 domain이 쓰는 값 타입과 에러코드가 `client/` 아래에 놓여 방향이 거꾸로 읽히고, `libs/`의 모듈 규칙(무엇을 어디에 두는가)이 `client/`까지 뻗는다.
- **에러코드 enum은 서비스에 두고 `libs/api`에는 code 문자열 목록만 둔다 (또는 클라이언트가 감싼다)**: 서비스의 `shared/domain/exception/<Svc>ErrorCode`가 자리를 지킨다. 대신 같은 code가 서비스의 enum과 공유 목록 두 곳에 적혀 다시 두 벌이 되고, 둘을 맞추는 테스트가 필요해진다.
- **와이어 enum을 `libs/api`에 두고 서버 도메인은 자기 enum을 따로 가진 채 경계에서 옮긴다**: 도메인이 API의 모양과 떨어진다. 대신 지금은 두 enum의 값이 하나도 다르지 않아 옮기는 코드와 "둘이 같다"는 테스트만 늘어난다. 도메인에만 있는 상태가 생기는 enum에 한해 그때 나눈다.
- **값 타입의 자리 기준을 그대로 둔다 ("여러 서비스가 쓰는가")**: F001 §3과 `domain/<agg>/vo`가 바뀌지 않는다. 대신 한 서비스만 쓰지만 화면이 폼 검증에 쓰는 값(`ProductName` · `PageSize` · `TrackingNo`)의 규칙이 서비스 안에 남아 클라이언트가 다시 적는다. 이 결정이 풀려는 중복이 그대로 남는다.
- **DTO에 `@Serializable`을 달고 클라이언트가 `kotlinx.serialization`으로 읽는다**: 클라이언트가 필드 이름을 문자열 키로 적지 않아도 된다. 대신 `libs/api`가 직렬화 라이브러리에 의존하게 되어 서버 빌드에도 그 의존(와 버전)이 들어오고, 한 타입을 Jackson(쓰기)과 `kotlinx.serialization`(읽기)이 각자 해석한다. 서버에 직렬화 플러그인이 함께 들어오면 Spring WebFlux가 그 타입에 Jackson 대신 `kotlinx.serialization` 코덱을 고를 수 있는데 Boot 4.2에서의 동작은 확인하지 못했다. 필드 이름 어긋남은 단계 3의 테스트가 잡는다.
- **전부 공유한다 (도메인 모델 · 계산 함수까지)**: 금액 · 배송비 계산을 한 번만 쓴다. 대신 서버의 도메인 모델이 화면의 사정(표시용 필드, 부분 로딩)과, 화면 모델이 서버의 사정(불변식, 영속성 매핑)과 묶인다. 서비스가 자기 모델을 고칠 때마다 콘솔이 다시 빌드된다. 더미 백엔드는 F001의 규칙을 서버와 따로 구현해 화면을 먼저 만들려는 것이라(ADR-0011) 같은 코드를 쓰면 목적이 사라진다.
- **`libs/api`의 소스 한 벌을 두 빌드가 각자 컴파일한다 (채택)**: 서버에 KMP 플러그인이 들어오지 않고, 두 빌드가 Kotlin 버전을 맞출 필요가 없고, 계약과 양쪽 사용처를 한 커밋에서 고친다. 대신 소스가 두 컴파일러의 공통 부분에 묶이고, 서버 빌드만 돌려서는 js에서 깨지는 코드를 알 수 없다.

## 결과
- 계약을 고치면 양쪽이 컴파일에서 깨진다. 경로 · 에러코드 · enum · 값 규칙은 한 곳만 고치고, DTO의 필드를 더하거나 빼면 서버의 매핑과 클라이언트의 읽기가 생성자 호출에서 깨진다. 클라이언트가 JSON 키를 문자열로 적는 것은 남고, 그 어긋남은 단계 3의 테스트가 본다.
- `libs/api`를 고친 커밋은 두 빌드를 모두 돌려야 한다. 루트 빌드는 jvm만 컴파일하므로 `java.*`를 쓴 코드나 js에서 다르게 도는 코드(정규식 · `Long` 산술)는 `client/`의 `allTests`(jvm + js)에서만 드러난다.
- `libs/api`가 바뀌면 서비스 전부와 콘솔이 다시 빌드 · 배포 대상이 된다. 지금 `libs/contracts`가 바뀔 때 서비스 전부가 대상인 것과 같고, 콘솔이 더해진다.
- 콘솔 이미지의 빌드 컨텍스트가 `client/` 하나에서 두 경로로 늘고 `client/Dockerfile`의 경로가 바뀐다. `client/`만 떼어서는 빌드되지 않는다.
- `libs/api`의 소스는 낮은 쪽 Kotlin(서버)의 언어 기능만 쓴다. 클라이언트가 Kotlin을 올려도 이 모듈에서는 새 기능을 쓰지 못한다.
- 서비스의 도메인에서 API 값 타입과 와이어 enum이 빠져나간다. `domain/<agg>/vo` · `enums`에는 밖에 내지 않는 것만 남는다. import 경로가 바뀐다: 서버에서 `contracts.vo`를 쓰는 파일 22개, 클라이언트에서 `client.contract`를 쓰는 파일 91개(`core` 36 · `demo` 25 · `web` 30).
- 포맷은 루트 빌드의 Spotless(ktlint)가 본다. 클라이언트 빌드에는 ktlint가 없다. 소스에 주석을 쓰지 않는 규칙은 양쪽이 같다.
- 더미 백엔드와 서버가 같은 규칙을 두 번 구현하는 것(ADR-0011 결과)은 값의 규칙과 판매 규칙 값에서만 풀린다. 계산과 흐름은 여전히 두 번이다.
- gateway의 라우트(`config-repo/api-gateway.yml`)와 nginx의 경로는 yml · conf라 이 모듈을 쓰지 못한다. 경로가 바뀌면 거기는 손으로 고친다.
- 이 결정에 따라 고칠 문서와 설정이다. 고치는 때는 "옮기는 순서"를 따른다.
  - `docs/adr/0011`: `contract` 모듈의 행("서버와의 약속을 옮긴 상수" → `libs/api`의 소스를 컴파일하는 모듈), "독립 빌드" 대목에 소스 폴더 하나를 읽는다는 것, 대안 "`libs/contracts`를 KMP로 바꿔 공유한다"에 이 ADR 참조, 결과의 "계약 값이 … 두 곳에 있다" · "응답 본문의 모양" 두 줄.
  - `client/README.md`: 구조 표의 `contract` 행, "`java.*`를 쓰면 빌드가 깨진다" 대목, 규칙의 "서버 계약 값은 `contract`에만 적는다".
  - `CLAUDE.md`: "공유 모듈 세 개" 절(넷, 질문 문장), "예외" 절의 에러코드 enum 자리, "도메인 값 규칙"의 값 타입 자리 · `Math.multiplyExact`, "서비스 내부 구조"의 domain 의존(`stdlib · kernel · contracts만`) · DTO 매핑(`from()` / `toCommand()`), "모노레포 구조"의 `libs/` · `client/` 줄, 리뷰 체크리스트 5 · 6 · 7.
  - `docs/design/F001` §2 · §3: 값 타입의 자리 규칙, `Math.*Exact` 표현. §6: 호환 규칙(더하기만) 한 줄.
  - `deploy/README.md` · `deploy/deploy.sh` · `client/Dockerfile` · `.dockerignore`의 설명 주석, `docs/plan/M4-console.md`의 "단계 06 전에" 대목.

## 되돌리는 조건
- 단계 0의 확인 셋 중 하나가 안 될 때: 두 컴파일러가 같은 소스를 받지 못하거나, KMP 플러그인 · IDE가 프로젝트 폴더 밖의 소스 폴더를 받지 못하거나, 콘솔 이미지를 두 경로의 컨텍스트로 빌드할 수 없을 때 (소스를 `client/contract`에 두고 서버가 읽는 대안, 복합 빌드, 두 벌 + 대조 테스트를 다시 본다)
- 두 컴파일러의 공통 부분이 좁아져 `libs/api`를 양쪽에서 컴파일할 수 없게 될 때 (Kotlin 버전을 맞추거나 복합 빌드를 다시 본다)
- Kotlin이 아닌 클라이언트가 같은 API를 쓰게 될 때 (스키마를 정본으로 두고 생성하는 길을 다시 본다)
- 콘솔을 다른 저장소로 떼어 낼 때 (발행한 산출물을 버전으로 받는 길을 다시 본다)
- 클라이언트가 JSON 키를 손으로 적는 데서 어긋남이 되풀이될 때 (DTO에 `@Serializable`을 다는 대안을 다시 본다)
