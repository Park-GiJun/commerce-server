# M5-00. 먼저 정한 것

> 근거: [M5](../M5-display.md) · [F002](../../design/F002-display-main.md) · [ADR-0012](../../adr/0012-display-service.md).
> 끝나면: 단계 01~06과 10의 앞부분을 시작할 때 다시 물을 것이 없다.

설계(F002 · ADR-0012)는 바꾸지 않았다. 정한 것은 만드는 순서와 그 순서 때문에 옮긴 할 일이다.

## 정한 것

- [x] 1. **행사 · 기획전을 먼저 낸다.** 순서는 01 → 03 → 04 → 05 → 06 → 10의 앞부분(콘솔의 행사 · 기획전을 gateway에 잇기)이다. 판매 집계 · 순위 · 맞춤상품(07~09)은 그 뒤다. 메인 화면의 행사 · 기획전이 브라우저 저장본이 아니라 `commerce_display`에서 나오게 하는 것이 먼저다.
- [x] 2. **`order.order.paid.v1`의 보존 90일은 07에서 한다.** 보존을 늘리는 이유가 구매 이력을 다시 만드는 범위(F002 §8.4)이고, 그 토픽을 소비하는 리스너가 07에 생긴다. 01의 `KafkaTopicsConfig`는 `product.published`만 요구하고 07에서 `order.paid`를 더한다.
- [x] 3. **홈서버 배포 등록(compose · `deploy.sh` · env 예시)은 10의 앞부분에서 한다 (아래 8).** 01에서 등록하면 `DISPLAY_DB`가 없는 홈서버의 다음 배포가 compose에서 멈춘다. 등록 전까지 `services/display-service/**`의 변경은 `deploy.sh`가 "대상을 정하지 못한 파일"로 알리고 넘어간다.
- [x] 4. **02(계약)는 M1에서 끝나 있다.** `CategoryId`는 `libs/contracts/vo`에 있고 `ProductPublishedV1.categoryId`는 실려 있다. 필드가 없는 레코드를 `null`로 읽는 것은 06의 리스너 테스트에서 본다.
- [x] 5. **표 일곱은 03에서 한 번에 만든다.** `sales_bucket` · `member_purchase`는 07까지 쓰는 코드가 없지만 F002 §5.1의 표를 마이그레이션 하나로 둔다.
- [x] 6. **콘솔은 영역별로 구현을 고른다 (10의 앞부분).** `DisplayApi`는 `CommerceApi`와 따로다. `mixed` 모드에서 행사 · 기획전의 **공개 조회**(띠 · 배너 · 기획전 목록 · 상세)는 gateway로 가고, 순위 · 맞춤상품은 07~09가 끝날 때까지 더미다. 관리자의 행사 · 기획전 화면은 운영 콘솔에서 "아직 gateway에 연결되지 않은 기능"으로 답한다: `user-service`에 로그인 · 토큰 발급이 없어 `/api/admin/**`를 통과할 토큰이 없고, 콘솔의 gateway 구현에 쓰기 · `Authorization`이 없다 (M4-06 단계 5). 로그인이 생기면 잇는다.
- [x] 7. **처음 데이터와 그 뒤의 내용 관리는 관리자 API로 한다 (10의 앞부분).** `infra/seed/display.json`이 정본이고 `infra/seed/display.sh`가 `display-service`의 관리자 API(`/api/admin/display/**`)로 만들고 공개한다. DB에 직접 넣지 않아 API의 검증(사본에 있는 상품인지 등)을 탄다. 기획전의 상품은 slug로 적고 스크립트가 상품 번호를 찾는다.
  - 로그인이 생기기 전에는 gateway를 거치지 않고 서비스에 직접 보내고 `X-User-Id`를 싣는다. 주소와 행위자는 env로 받는다. 스크립트 · 문서에 호스트 주소 · 계정을 적지 않는다.
  - 다시 돌려도 같은 것이 둘 생기지 않는다(멱등).
  - 서비스에 직접 보내는 길은 임시다. 로그인이 생기면 gateway로 바꾼다 (`infra/seed/README.md`).
- [x] 8. **홈서버 배포 등록은 따로 떼어 맨 마지막 PR로 올린다.** compose · `deploy.sh` · env 예시가 든 PR은 운영에 필요한 것의 목록과 함께 사용자가 보고 머지한다.

## 남은 것

- 순위 조회의 비용(단계 08 전): [M5](../M5-display.md) "먼저 정할 설계".
