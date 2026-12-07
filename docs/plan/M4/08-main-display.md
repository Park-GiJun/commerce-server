# M4-08. 메인 화면: 전시의 다섯 영역을 더미로

> 근거: [F002 §2 · §3 · §5 · §6 · §8 · §9](../../design/F002-display-main.md) · [ADR-0012](../../adr/0012-display-service.md) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [M4 "화면 기준"](../M4-console.md). 선행: M4-04 · M4-09.
> 끝나면: 콘솔의 첫 화면이 전체 상품 목록이 아니라 전시다. 이벤트 띠 · 배너, 기획전, 인기상품, 실시간랭킹, 맞춤상품이 더미 백엔드 위에서 F002의 규칙대로 보이고, 관리자가 이벤트와 기획전을 만들어 공개 · 종료한다. 백엔드(`display-service`)는 [M5](../M5-display.md)다.

## 단계

- [x] 1. 문서: 구매 이력을 다시 만드는 범위를 `order.paid`의 보존으로 푼다 (F002 §7 · §8.4, ADR-0012, M5 계획의 할 일). M4 계획의 단계 표 · 화면 기준 (Claude, 문서 커밋을 따로 둔다)
- [ ] 2. `contract`: 전시의 경로(`DisplayApiPaths` · `AdminDisplayApiPaths`), enum(`PromotionPlacement` · `DisplayStatus` · `RecommendationBasis` · `BucketGranularity`), 규칙 값(`DisplayRules`), 에러코드 (Claude)
- [ ] 3. `core`: 전시 포트 `DisplayApi`, 화면 모델, 순수 함수(노출 판정 · 노출 순서, 버킷 자리 · 창 · 정리, 순위의 동률, 맞춤상품), 관리자 폼 규칙, 문구, 라우트(`/` · `/products` · `/exhibitions/{exhibitionId}` · `/admin/promotions` · `/admin/exhibitions`) (Claude)
- [ ] 4. `demo`: 행사 · 기획전의 상태 전이와 공개 조회, 결제 승인에서 판매 버킷 · 구매 이력, 순위 둘, 맞춤상품, 버킷 정리, 전시 시드, 저장본 `version` 4 (Claude)
- [ ] 5. `web`: 메인 화면, 기획전 상세, 전체 상품 목록의 주소 이동, 관리자의 이벤트 · 기획전 화면, 자리 배너 (Claude)
- [ ] 6. 상품 그림 (`client/web/src/jsMain/resources/images/products/<slug>.webp`, M4-09의 단계 6)
- [ ] 7. `client/README.md`, 확인과 스크린샷 (Claude)

## 확인 기준

- `client/`에서 `./gradlew clean allTests :web:jsBrowserDistribution`이 통과한다.
- 개발 서버(`http://localhost:19630`) + 헤드리스 Chrome으로 메인 화면이 로그인 전 · 후에 돌고, 주문을 결제한 뒤 순위와 맞춤상품이 바뀌고, 관리자가 만든 이벤트 · 기획전이 메인에 나온다. 데스크톱(1440px) · 390px · 키보드, 콘솔 오류.

## 규칙과 테스트

## 기록
