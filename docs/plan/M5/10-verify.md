# M5-10. 콘솔 잇기 · 처음 데이터 · 배포 등록 · 확인

> 근거: [F002 §6](../../design/F002-display-main.md) · [00 결정 6~8](00-decisions.md) · [ADR-0009](../../adr/0009-homeserver-deploy.md). 선행: [04](04-promotion-exhibition.md) · [06](06-product-copy.md).
> 끝나면: 운영 콘솔의 메인이 이벤트(띠 · 배너)와 기획전을 gateway 경유로 `display-service`의 DB에서 읽는다.

순서는 앞부분(1~3) → 07 · 08 · 09 → 나머지(4~)다 ([00](00-decisions.md)).

## 단계

- [x] 1. 콘솔: `GatewayDisplayApi`(공개 조회 셋: `GET /api/display/promotions` · `/exhibitions` · `/exhibitions/{id}`)와 `MixedDisplayApi`(이벤트 · 기획전은 gateway, 순위 · 맞춤상품은 더미, 관리자 기능은 미연결). `mixed` 모드의 `Backend.display`가 이것이다. 관리자의 이벤트 · 기획전 화면은 `demo` 모드에서만 열린다 (`Backend.DISPLAY_ADMIN`)
- [x] 2. 처음 데이터: `infra/seed/display.json`(기획전 7 · 배너 4 · 띠 2, 더미의 `DemoDisplaySeed`와 같은 내용)과 `infra/seed/display.sh`(관리자 API로 넣는다, 멱등). 둘이 어긋나면 `client`의 `DisplaySeedFileTest`가 실패한다
- [x] 3. 홈서버 배포 등록: `deploy/docker-compose.yml` · `deploy/deploy.sh` · `deploy/.env.example` · `deploy/README.md`. 운영에서 할 일 목록은 PR #77의 본문이다. 운영 적용 · 확인은 4다
- [ ] 4. 홈서버에 올려 확인(로컬에서는 띄워 보지 않았다): `display-service`와 gateway · config-server · catalog-service를 먼저 올린다 → 시드 → 콘솔. 리스너 등록, `lb://catalog-service`, 사본 채우기 완료, gateway 경유 공개 조회
- [ ] 5. 콘솔에 순위 · 맞춤상품을 잇는다 (07~09 뒤)
- [ ] 6. 관리자 화면을 gateway에 잇는다 (로그인이 gateway에 연결된 뒤). `display.sh`를 gateway + 토큰으로 바꾼다
- [ ] 7. 감사 쿼리, 다시 만들기 · 다시 채우기 절차, 한 바퀴 확인

## 정한 것

- **`mixed` 모드에서 화면 코드는 그대로다.** 메인 · 기획전 상세는 `Backend.display`만 부르고, 무엇이 gateway이고 무엇이 더미인지는 `MixedDisplayApi`가 정한다. 바뀐 화면은 관리자의 이벤트 · 기획전 섹션이 안내를 놓는 조건 하나다.
- **`gateway` 모드는 그대로 둔다.** 메인 · 기획전 상세가 안내를 놓는다. 순위 · 맞춤상품이 없는 메인을 따로 만들지 않고, 5에서 한 번에 잇는다.
- **`mixed`의 순위 · 맞춤상품은 더미의 판매에서 나온다.** 그 상품 번호는 더미 시드의 번호이고, 운영 DB의 번호(dev 시드의 `P0001`~)와 같은 순서다.
- **시드의 기간은 넣는 순간부터의 날수이고, 노출 중인 것의 끝은 1년 뒤다** (사용자 결정). 고치는 API가 없어 짧게 잡으면 메인이 금방 빈다. 시작 전 · 초안 · 끝낸 것은 더미와 같은 길이다. 더미 시드(`DemoDisplaySeed`)는 그대로 두고, `DisplaySeedFileTest`는 기간의 길이를 빼고 견준다.
- **`display.sh`는 임시로 서비스에 직접 보낸다** ([00 결정 8](00-decisions.md), [infra/seed/README.md](../../../infra/seed/README.md)). 상품 번호는 `catalog`의 공개 상품 목록에서 이름으로 찾는다.

## 확인 기준

- `client/`에서 `./gradlew :core:allTests :demo:allTests :web:checkStructure`가 통과한다.
- `bash infra/seed/display.sh --dry-run`이 기획전 7 · 배너 4 · 띠 2를 적는다.
