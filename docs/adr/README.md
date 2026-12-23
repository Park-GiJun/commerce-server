# ADR 목록

| # | 제목 | 주제 | 상태 |
|---|---|---|---|
| [0001](0001-inherit-trading-server-skeleton.md) | 스택 · 컨벤션 · 골격은 trading-server를 승계한다 | 골격 · 스택 | Accepted (WebFlux · R2DBC와 OpenFeign 금지는 0018 · 0019가 대신한다) |
| [0002](0002-discovery-and-config-server.md) | 서비스를 일곱으로 나누고 Eureka · Config Server를 둔다 | 경계 · 플랫폼 | Accepted |
| [0003](0003-order-saga-and-data-ownership.md) | 재고는 inventory, 주문 상태는 order, 결제 결과는 payment가 갖고 주문은 사가로 흐른다 | 경계 · 사가 | Accepted |
| [0004](0004-jwt-es256-gateway-verification.md) | 접근 토큰은 user-service가 ES256으로 서명하고 gateway가 공개키로 검증한다 | 인증 | Accepted |
| [0005](0005-outbox-relay.md) | outbox는 서비스마다 한 줄로 도는 relay가 `id` 순으로 보내고, 실패하면 멈춘다 | 메시징 | Accepted |
| [0006](0006-api-version-by-header.md) | API 버전은 요청 헤더 `X-API-Version`으로 받고 경로에 넣지 않는다 | API | Accepted |
| [0007](0007-flyway-container-outside-apps.md) | 마이그레이션은 앱 바깥의 Flyway 컨테이너가 앱 롤로 적용한다 | DB | Accepted |
| [0008](0008-kafka-topic-and-group-prefix.md) | Kafka 토픽 이름과 컨슈머 그룹에 `commerce` 접두사를 붙인다 | 메시징 | Accepted |
| [0009](0009-homeserver-deploy-registry-images.md) | 홈서버에 compose로 올리고, 이미지는 Gitea 레지스트리에 push한 뒤 VERSION 태그로 pull해 배포한다 | 배포 | Accepted (빌드 · push · pull은 0017이 대신한다) |
| [0010](0010-read-replica-for-query-api.md) | 조회 API는 읽기 replica에서 읽고, 명령과 명령 안의 조회는 primary에서 한다 | DB | Accepted |
| [0011](0011-console-client-kmp-compose-html.md) | 콘솔은 `client/`의 Kotlin Multiplatform JS + Compose HTML로 만들고, 계약 · 공통 · 더미 · 웹 계층으로 나눈다 | 프런트엔드 | Accepted |
| [0012](0012-display-service.md) | 전시는 여덟 번째 서비스 display가 갖고, 순위는 결제된 주문 이벤트를 PostgreSQL 버킷 표에 집계해 만든다 | 경계 · 전시 | Accepted |
| [0013](0013-product-image-upload-object-storage.md) | 상품 이미지는 catalog가 multipart로 받아 S3 호환 오브젝트 저장소(Garage)에 넣고, 공개 주소 `/images/**`로 내보낸다 | 저장소 · 업로드 | Accepted |
| [0014](0014-image-build-on-build-server.md) | jar는 이미지 빌드 안에서 만들고, 이미지는 buildx 빌더가 주어지면 빌드 서버에서 빌드한다 | 배포 · 빌드 | Superseded (0017) |
| [0015](0015-shared-api-contract-source.md) | 공개 API 계약은 `libs/api`의 순수 Kotlin 소스 한 벌이고, 서버 빌드와 클라이언트 빌드가 같은 소스를 각자 컴파일한다 | 계약 · 빌드 | Accepted |
| [0016](0016-audit-columns-on-human-edited-tables.md) | 감사 컬럼(`created_by` · `updated_at` · `updated_by`)은 사람이 바꾸는 표에만 두고, 값은 앱이 `Clock`과 `X-User-Id`로 채운다 | DB · 감사 | Accepted |
| [0017](0017-build-on-homeserver-without-registry.md) | 이미지는 홈서버에서 docker compose build로 하나씩 만들어 바로 띄우고, 레지스트리를 쓰지 않는다 | 배포 · 빌드 | Accepted |
| [0018](0018-synchronous-stack-mvc-jdbc-virtual-threads.md) | 서버는 Spring MVC · JDBC · 가상 스레드의 동기 코드로 쓰고, WebFlux · 코루틴 · R2DBC를 걷어 낸다 | 스택 | Accepted |
| [0019](0019-openfeign-resilience4j-for-internal-queries.md) | 서비스 간 조회는 OpenFeign으로 부르고 Resilience4j 서킷 브레이커로 감싼다 | 서비스 간 조회 · 장애 대응 | Accepted |

템플릿: 맥락 → 결정 → 대안 → 결과(트레이드오프)

0001 · 0002 · 0004 · 0005 · 0006 · 0007은 trading-server의 같은 결정(각각 trading ADR-0001 · 0002 · 0004 · 0007 · 0012 · 0015)을 이 저장소에 다시 적은 것이다. 스택의 버전은 승계하지 않고 이 저장소가 따로 올린다 (0001). 0011은 trading ADR-0008 · 0009의 스택과 계층을 승계하고 화면 결정만 이 저장소의 것으로 적었다.
