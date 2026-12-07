# ADR-0008. Kafka 토픽 이름과 컨슈머 그룹에 `commerce` 접두사를 붙인다

- 상태: Accepted · 2026-12-04
- 관련: [ADR-0005](0005-outbox-relay.md), [ADR-0009](0009-homeserver-deploy-registry-images.md), [F001 §7](../design/F001-core-commerce-loop.md), `CLAUDE.md` "Kafka 규칙"

## 맥락
- 홈서버에는 Kafka 브로커가 한 대(`infra-kafka`)뿐이고 trading-server 등 다른 저장소와 함께 쓴다. 이 저장소가 따로 브로커를 띄우지 않는다 (ADR-0009).
- 토픽 이름을 `<context>.<subject>.<event>.v<N>`으로만 지으면 다른 저장소와 겹친다. 실제로 trading-server가 이미 `order.order.placed.v1`을 쓰고 있다. 같은 토픽에 두 저장소가 쓰면 서로의 레코드를 받아 계약 위반으로 DLT에 쌓이거나, 더 나쁘게는 형식이 우연히 맞아 처리된다.
- 컨슈머 그룹도 같다. 기본값 `order-service` · `user-service`는 trading-server의 그룹 이름과 같다. 그룹이 같으면 파티션을 나눠 가져 레코드를 놓친다.
- 브로커 ACL은 없다 (단일 브로커, 인증 없음). 이름으로 가르는 것이 유일한 격리다.

## 결정
- **토픽 이름은 `commerce.<context>.<subject>.<event>.v<N>`이다.** 예: `commerce.order.order.placed.v1`. DLT는 그 뒤에 `.DLT`를 붙인다 (`commerce.order.order.placed.v1.DLT`).
  - 정본은 `libs/contracts`의 `CommerceTopics`이고 `infra/kafka/topics.txt`는 거기서 만든다. F001 §7 표도 같은 이름을 쓴다.
  - envelope의 `eventType`은 토픽에서 `.v<N>`을 뺀 것이므로 접두사를 포함한다 (`commerce.order.order.placed`).
- **컨슈머 그룹은 `commerce-<svc>-service`다.** 예: `commerce-order-service`. 서비스별 yml(`config-repo/<svc>-service.yml`)의 `${KAFKA_GROUP_<SVC>:commerce-<svc>-service}` 기본값으로 둔다.
- 로컬 dev 브로커도 같은 이름을 쓴다. 환경마다 이름이 달라지지 않게 접두사를 env로 바꾸지 않는다.
- `processed_event.consumer`(`<서비스 이름>.<리스너 이름>`)는 DB 안의 값이라 접두사를 붙이지 않는다.

## 대안
- **브로커를 하나 더 띄운다 (`commerce-kafka`)**: 격리는 완전하다. 대신 N100 홈서버에 JVM 하나가 더 돌고, lab-server의 kafka-exporter · 대시보드가 브로커 하나만 본다.
- **접두사를 env로 받는다 (`KAFKA_TOPIC_PREFIX`)**: 환경마다 다르게 지을 수 있다. 대신 토픽 이름이 상수가 아니게 되어 `topics.txt`와 테스트가 환경을 알아야 하고, 계약 문서의 이름과 실제 이름이 달라진다.
- **trading-server 쪽 이름을 바꾼다**: 이미 배포된 토픽 · 그룹을 옮기는 일이고 다른 저장소의 결정이다.

## 결과
- 같은 브로커에 저장소가 더 생겨도 이름이 겹치지 않는다. 다른 저장소도 자기 접두사를 쓰면 된다.
- 토픽 이름이 길어진다. `eventId`는 토픽 이름을 쓰지 않으므로 64자 제한과 상관없다.
- lab-server의 kafka-exporter 지표에서 `topic=~"commerce\\..*"`, `consumergroup=~"commerce-.*"`로 이 저장소만 고를 수 있다.
