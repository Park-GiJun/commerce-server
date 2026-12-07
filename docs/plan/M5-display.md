# M5. 전시: display-service로 메인 화면의 다섯 영역을 채운다

> 상태: 계획 · 작성: 2026-12-08 · 근거: [F002](../design/F002-display-main.md) · [ADR-0012](../adr/0012-display-service.md) · [ADR-0010](../adr/0010-read-replica-for-query-api.md) · [F001 §7](../design/F001-core-commerce-loop.md). 선행: M1 (상품 공개 · 주문 · 결제가 돌아 `product.published` · `order.paid`가 나온다)

## 목표

**관리자가 행사와 기획전을 만들어 공개하고, 결제된 주문이 인기상품 · 실시간랭킹에 반영되고, 회원이 자기가 산 분류의 맞춤상품을 본다. 콘솔의 메인 화면이 더미 대신 gateway 경유로 같은 다섯 영역을 보여 준다.**

콘솔의 메인 화면(더미)은 M4에서 먼저 만든다 ([M4](M4-console.md) 단계 08). 이 마일스톤은 백엔드다.

## 완료 기준 (DoD)

- [ ] `display-service`가 로컬 · 홈서버에서 설정을 받아 뜨고 Eureka에 등록되고 `commerce_display`에 붙는다. gateway가 `/api/display/**` · `/api/admin/display/**`를 넘긴다.
- [ ] 행사 · 기획전: 생성(`DRAFT`) → 공개 → 기간 안에서 공개 조회에 보인다 → 종료하면 사라진다. 기간 밖 · `DRAFT` · `ENDED`는 공개 조회에 없다. 노출 판정이 `Clock`을 바꿔 가며 테스트된다.
- [ ] 사본에 없는 상품을 넣은 기획전은 422다. 끝 시각이 지난 것의 공개는 422, `DRAFT`가 아닌 것의 공개는 409다.
- [ ] 결제 승인된 주문의 줄 수량이 분 · 시 버킷에 들어가고, `GET /api/display/rankings/realtime` · `popular`가 F002 §2의 동률 규칙대로 준다. 결제하지 않은 주문 · 취소 · 만료된 주문은 순위에 없다.
- [ ] 같은 `order.paid`를 두 번 넣어도 버킷 수량 · 구매 이력 · `processed_event` 행 수가 그대로다.
- [ ] 버킷 정리가 보존이 지난 버킷만 지우고, 정리가 멈춰 있어도 순위가 같다.
- [ ] 맞춤상품: 주문이 없는 회원은 전체 인기상품(`POPULAR`), 결제한 회원은 그 분류의 아직 사지 않은 인기상품(`PURCHASED_CATEGORY`)을 받는다. 토큰이 없으면 401이다. `recommend`의 갈래마다 단위 테스트가 있다.
- [ ] 감사 쿼리: 버킷이 차 있는 구간에서 상품마다 `MINUTE` 버킷의 합 = `HOUR` 버킷의 합이다 (F002 §9-3).
- [ ] 집계를 다시 만드는 절차(F002 §8.4)를 한 번 돌려 순위가 같게 나온다.
- [ ] 콘솔의 메인 화면이 `CommerceApi`의 HTTP 구현으로 같은 다섯 영역을 보여 준다. 화면 코드는 고치지 않는다.

## 단계

| # | 파일 | 범위 | 서비스 |
|---|---|---|---|
| 00 | M5/00-decisions.md | 아래 "먼저 정할 설계"를 정해 F002 · ADR에 적는다 | 문서 |
| 01 | M5/01-scaffold.md | 모듈 `services/display`(포트 19624, 패키지 `com.gijun.commerce.display`), `DisplayArchitectureTest`, `config-repo/display-service.yml`, gateway 라우트 · 공개 경로, `DISPLAY_DB` · `DISPLAY_DB_READ`, `infra/init-databases.sql` · `infra/db/display/V1__init.sql`, compose · `deploy.sh` · Jenkins, `KafkaTopicsConfig`. 아래 "01의 문서 · 설정 할 일" | display · platform · infra |
| 02 | M5/02-contracts.md | `CategoryId`를 `libs/contracts/vo`로, `ProductPublishedV1.categoryId`가 실려 있는지 확인 (M1에서 싣는다). 필드가 없는 레코드를 `null`로 읽는 테스트 | contracts · catalog |
| 03 | M5/03-tables.md | 표 여섯(F002 §5.1): 마이그레이션 · Exposed `object` · 왕복 테스트 | display |
| 04 | M5/04-promotion-exhibition.md | 행사 · 기획전: 값 타입, 상태 전이, 노출 판정(`isVisible`), 관리자 API · 공개 조회, `DisplayErrorCode` | display |
| 05 | M5/05-copy-sales.md | 리스너 둘: `product.published` → 사본, `order.paid` → 판매 버킷 · 구매 이력 (`bucketsOf`, 쓰는 순서, 멱등) | display |
| 06 | M5/06-ranking.md | 순위 조회 둘(`windowOf`, 동률 규칙), 버킷 정리(`sweepCutoff`, 주기 설정) | display |
| 07 | M5/07-recommendation.md | 맞춤상품(`recommend`), 회원용 조회 | display |
| 08 | M5/08-verify.md | 감사 쿼리, 다시 만들기 절차, 콘솔의 HTTP 구현에 전시 API를 잇는다, 한 바퀴 확인 | 전부 |

단계 파일은 그 단계를 시작할 때 만든다. 진행 상황은 단계 파일에만 적는다.

**01의 문서 · 설정 할 일** (서비스가 실제로 여덟이 되는 때 맞추는 것)

- `CLAUDE.md`: 프로젝트 개요의 서비스 수와 목록, "모듈과 포트" 표(`display-service` · 19624 · `commerce_display`), 패키지 루트 목록(`display`), 에러코드 enum 목록(`DisplayErrorCode`), DB URL 환경변수 목록(`DISPLAY_DB`), 불변식 3의 소유자 목록.
- ADR-0006(버전 설정이 있는 서비스 수) · ADR-0007(database 수) · ADR-0010(풀 수 8 × 5 = 40) · `config-repo/application.yml`의 풀 주석 · `infra/db/README.md`의 database 수.
- gateway `SecurityConfig`: `GET /api/display/**`를 `permitAll`에 더하되 `/api/display/recommendations/**`는 인증을 요구한다 (더 좁은 규칙을 먼저 둔다). `config-repo/api-gateway.yml`에 display 라우트(`/api/display/**` · `/api/admin/display/**`).
- `display`는 토픽을 만들지 않는다. `CommerceTopics` · `topics.txt`는 그대로다.

## 먼저 정할 설계 (코드보다 문서)

- **단계 00 — 새 컨슈머 그룹이 오래된 `product.published`를 받는 방법.** 토픽 보존이 7일이라 `display`가 처음 뜨기 7일보다 전에 공개된 상품은 사본이 생기지 않는다 (F002 §7). 안은 셋이다: `product.published`만 보존을 무제한으로 둔다(상품마다 한 건이라 작다), `catalog`가 공개 상품을 같은 `eventId`로 다시 내보낸다(다른 소비자는 `processed_event`가 흡수한다), `display`가 `catalog`의 내부 조회로 처음 한 번 채운다(서비스 간 동기 조회가 하나 는다). 정하면 F002 §7 · ADR-0012 결과와 `create-topics.sh`를 맞춘다.
- **단계 00 — 구매 이력의 보존.** 다시 만들기(F002 §8.4)는 7일까지만 돌아온다. 그보다 오래된 구매 이력이 필요하면 `order.paid`의 보존을 늘리거나 다시 만들 때 `member_purchase`는 비우지 않는 절차로 바꾼다.
- **단계 06 전에 — 순위 조회의 비용.** 창 안의 버킷 합이 조회마다 도는 것으로 충분한지 홈서버에서 잰다. 모자라면 미리 합친 표 또는 Redis를 ADR로 정한다 (ADR-0012 대안).

## M5에서 하지 않는 것

- F002 §11의 것 전부: 조회수 · 찜 기준 순위, 기계 학습 추천, 비로그인 개인화, 분류별 순위, 행사 · 기획전 수정, 품절 반영, 결제 후 취소의 차감
- Redis · 캐시 — 필요가 측정되면
- 관리자 콘솔의 행사 · 기획전 화면 — 콘솔 계획에서 따로 잡는다
