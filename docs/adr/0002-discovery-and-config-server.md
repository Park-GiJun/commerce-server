# ADR-0002. 서비스를 일곱으로 나누고 Eureka · Config Server를 둔다

- 상태: Accepted · 2026-12-04
- 관련: [ADR-0001](0001-inherit-trading-server-skeleton.md), [ADR-0012](0012-display-service.md), [F001 §4](../design/F001-core-commerce-loop.md), `CLAUDE.md` "모듈과 포트" · "인프라"

## 맥락
- 학습 프로젝트다. 외부 트래픽이 거의 없고 홈서버 메모리에 여유가 있어, 서비스 경계와 사가를 직접 다뤄 보는 쪽이 목적에 맞다.
- 커머스의 한 주문에는 상품 · 장바구니 · 주문 · 재고 · 결제 · 배송이 걸리고, 각각 다른 데이터를 갖는다.

## 결정
- **서비스는 일곱이다**: `user`(회원 · 로그인) · `catalog`(상품) · `inventory`(재고) · `cart`(장바구니) · `order`(주문 · 상태) · `payment`(결제) · `shipping`(배송). 경계의 세부는 F001 §4.
- **여덟 번째 서비스 `display`(전시)는 [ADR-0012](0012-display-service.md)가 더한다.** 같은 디스커버리 · 설정 규칙을 따른다.
- **서비스 디스커버리는 Eureka**다. gateway 라우트와 서비스 간 조회 클라이언트는 `lb://<svc>-service`로 찾는다. 주소를 설정에 적지 않는다.
- **설정은 Config Server(native)로 받는다.** 공통은 `config-repo/application.yml`, 서비스별은 `config-repo/<이름>.yml`.
- **서비스의 로컬 `application.yml`에는 이름과 `spring.config.import: configserver:${CONFIG_SERVER_URL}`만 둔다.** Config Server에 붙지 못하면 부팅이 실패한다.
- **시크릿은 `config-repo/`에 두지 않는다.** `${ENV}` 자리표시자로 적는다.

## 대안
- **`cart`를 `order`에 합친다**: JVM 하나가 줄고 주문 접수 때 조회가 없어진다. 대신 서비스 간 조회 클라이언트(`@HttpExchange` + `lb://`)를 다뤄 볼 곳이 사라진다.
- **`shipping`을 `order`에 합친다**: 배송은 결제 뒤에만 시작하고 상태가 단순하다. 대신 사가 끝단이 한 서비스 안의 상태 전이가 되어, 이벤트로 이어지는 흐름의 마지막 칸을 연습하지 못한다.
- **고정 URL + env**: 구성요소가 둘 적다. 디스커버리와 중앙 설정을 다뤄 볼 기회가 없다.

## 결과
- JVM이 열 개다(플랫폼 3 + 서비스 7). `display`가 생기면 열한 개다 (ADR-0012).
- 모든 서비스의 부팅이 Config Server에 기댄다. 기동 순서는 `config-server` · `discovery-server` → 나머지.
- `config-server`와 `discovery-server`는 서블릿(Spring MVC) 앱이라 WebFlux · 코루틴 규칙의 예외다.
