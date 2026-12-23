# ADR-0001. 스택 · 컨벤션 · 골격은 trading-server를 승계한다

- 상태: Accepted · 2026-12-04. "스택의 구성" 가운데 WebFlux · 코루틴 · R2DBC와 JDBC 금지는 Superseded by [ADR-0018](0018-synchronous-stack-mvc-jdbc-virtual-threads.md), OpenFeign 금지는 Superseded by [ADR-0019](0019-openfeign-resilience4j-for-internal-queries.md). 나머지는 유효하다
- 관련: `CLAUDE.md`, [ADR-0009](0009-homeserver-deploy-registry-images.md), [M0](../plan/M0-bootstrap.md)

## 맥락
- 같은 홈서버에서 같은 스택으로 만든 sibling 저장소 `trading-server`(그 앞은 `reserve-server` · `fds-service`)에 빌드 · 공유 모듈 · outbox relay · 멱등 소비 · gateway JWT 검증 · 로컬 개발 인프라가 이미 있다.
- 골격과 배선을 처음부터 다시 만드는 구간이 가장 길고 배우는 것이 적다. 이 저장소에서 배우려는 것은 커머스 도메인의 사가 · 재고 정합성이다.

## 결정
- **스택의 구성은 trading-server와 같다**: Kotlin · JDK 25 · Spring Boot(WebFlux + 코루틴) · Spring Cloud(Gateway · Eureka · Config Server) · Exposed DSL(R2DBC) · PostgreSQL · `spring-kafka` · Micrometer Tracing(OTel). OpenFeign · Reactor Kafka · JDBC는 쓰지 않는다.
- **버전은 이 저장소가 따로 올린다**: Kotlin 2.4 · Spring Boot 4.2 · Spring Cloud 2026.0. 승계하는 것은 골격과 컨벤션이고, 버전을 trading-server와 맞춰 두지 않는다. 값의 정본은 `gradle/libs.versions.toml`이다. Kotlin · 코루틴 · Jackson은 Spring Boot BOM이 관리하는 값을 따르고, Spring Cloud는 start.spring.io 호환표에서 그 Boot와 맞는 트레인을 쓴다.
- **골격을 그대로 가져와 이름만 바꾼다**: `build-logic`(convention plugins `commerce.*`), `gradle/libs.versions.toml`, `libs/{kernel,shared,contracts}`, `platform/{api-gateway,config-server,discovery-server}`, `infra/` 스크립트, `./dev`.
- **이름**: 패키지 루트 `com.gijun.commerce`, 포트 대역 196xx, DB `commerce_*`, 앱 롤 `commerce_app`, 설정 접두사 `commerce.*`, 로컬 dev Postgres `25432` · Kafka `29092`(trading-server의 로컬 인프라와 함께 띄울 수 있게).
- **도메인은 가져오지 않는다**: 거래 도메인의 페이로드 · 값 타입 · `EventIds`는 뺐다. `CommerceTopics`에는 F001 §7의 토픽만 둔다.
- **가져오지 않은 것**: 배포(`deploy/` · `Dockerfile` · `Jenkinsfile`), 클라이언트(`client/`). 배포는 ADR-0009로 다시 정했고, 콘솔은 M4에서 정한다.

## 대안
- **빈 저장소에서 새로 세운다**: 골격 구간을 한 번 더 지나야 한다.
- **trading-server 안에 커머스 서비스를 더한다**: 저장소 하나로 관리되지만 두 도메인의 경계 · 토픽 · DB가 섞인다.

## 결과
- 골격 구간이 짧고, 두 저장소의 규칙이 같아 리뷰 기준을 그대로 쓴다.
- `libs/shared`를 두 저장소가 따로 가진다. 한쪽에서 고친 공통 코드는 다른 쪽에 손으로 옮긴다.
- 두 저장소의 버전이 다를 수 있다. trading-server의 공통 코드를 옮길 때는 이 저장소의 버전에서 컴파일 · 테스트로 확인한다.
