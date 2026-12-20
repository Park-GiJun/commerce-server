# M4-18. 관리자 화면 다듬기

> 근거: [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [client/README.md](../../../client/README.md) "디자인" · "규칙" · [M4 "화면 기준"](../M4-console.md) · [M4-05](05-admin.md) · [M4-08](08-main-display.md). 선행: M4-05 · M4-08 · M4-10.
> 끝나면: 관리자 섹션 여섯이 요청이 도는 동안 같은 일을 두 번 받지 않고, 목록이 실패해도 폼이 남고, 더 보기로 불러 둔 행이 갱신 뒤에도 남고, 되돌릴 수 없는 출고가 확인을 거친다. 새 기능은 없다.

콘솔 개선 넷(공통 · 구매자 탐색 · 구매 흐름 · 관리자) 가운데 관리자 몫이다. 넷이 worktree 넷에서 함께 돌았고, 이 단계가 가진 파일은 `feature/admin/` 전체, `ui/DsGrid.kt` · `ui/GridHtml.kt`와 `ui/`의 새 파일, `core`의 `AdminText`(와 `DisplayText.discarded` 한 줄), `styles.css`의 관리자 규칙이다.

## 단계

- [x] 1. `core`: 확인 창 · 빈 표 · 섹션 설명 · 버튼의 문구를 `AdminText`로, `DisplayText.discarded` (Claude)
- [x] 2. `ui`: 커서 목록 상태 `CursorListState`, `MoreButton`, `rememberNarrow`, `DsGrid`의 고른 행 · 정렬 끄기 · 열 숨기기, 표 안 버튼의 `disabled` · `aria-label` (Claude)
- [x] 3. `feature/admin`: 섹션 다섯을 `CursorListState`로 옮기고 `AdminLayout`을 목록 불러오기 밖으로, 보조 데이터의 `PanelLoad`, 출고 확인, 그만두기, 기획전 상품 보기, 이미지 올리기 (Claude)
- [x] 4. `styles.css`의 패널 높이, `client/README.md`, 확인과 스크린샷 (Claude)

## 확인 기준

- `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과한다.
- 산출물을 띄웠을 때 관리자 섹션 여섯이 1440px · 390px에서 가로 넘침 없이 나오고 콘솔 오류가 없다.
- 행을 고르면 표에 표시가 남고, 그만두면 초점이 그 행의 버튼으로 돌아간다.

## 한 것

감사가 뽑은 항목 번호를 그대로 쓴다.

1. **표 안 버튼의 중복 클릭.** 섹션이 처리 중인 행의 키(`CursorListState.busyKeys`)를 쥐고 행을 만들 때 `busy`로 싣는다. `actionButtonHtml`이 `disabled`와 `aria-label`을 받는다. 공개 · 종료 · 버리기 · 배송 완료가 해당된다. 확인 창이 떠 있는 동안에는 막지 않는다. 그때 행을 다시 그리면 창을 닫은 뒤 초점이 돌아갈 버튼이 사라지기 때문이다. 버튼의 이름은 `AdminText.actionOn`으로 행의 이름을 싣는다(상품 이름, 기획전 · 이벤트 제목, "김탁트 님의 배송").
2. **폼 패널을 목록 불러오기 밖으로.** 상품 · 재고 · 배송 · 이벤트 · 기획전에서 `AdminLayout`이 바깥이고 `ListLoadView`(재고는 `LoadView`)는 `main` 자리 안에만 있다. 필터를 바꾸는 동안 폼이 `inert`가 되지 않고, 목록이 실패해도 폼과 입력이 남는다. 분류는 폼이 나무 목록 자체를 입력으로 받아 그대로 뒀다.
3. **갱신 방식 통일.** 이벤트 · 기획전이 `version++`로 첫 페이지를 다시 읽던 것을 상품과 같은 방식으로 바꿨다: 바뀐 행만 고치고, 새 행은 앞에 붙이고, 필터와 맞지 않게 된 행은 뺀다(`CursorListState.put`). 더 보기는 이어 붙일 때 키로 중복을 거른다(`more`). 더 보기 블록 다섯 벌은 `MoreButton` + `CursorListState`로 합쳤다. 만들기 폼의 `onCreated`는 만든 것을 넘긴다.
4. **출고 확인.** 송장 번호를 넣고 「출고」를 누르면 받는 사람과 송장 번호를 되읽는 확인 창을 거친다(`AdminText.shipConfirm`).
5. **보조 데이터의 실패.** 상품 화면의 분류, 기획전 화면의 공개 상품을 `Load`로 쥔다. 실패하면 패널에 무엇을 못 하는지와 오류, 「다시 시도」가 나온다(`feature/admin/PanelLoad`). "소분류를 먼저 만들어 주세요"는 분류를 읽었는데 활성 소분류가 없을 때만 나온다.
6. **고른 행 표시.** `DsGrid`의 `currentKey`가 `<ds-grid>`의 `current`로 간다. 표가 `data-current` 행을 `--ds-grid-row-bg-selected`(= `--ds-color-bg-selected`)와 왼쪽 띠로 칠하므로 CSS를 더하지 않았다. 입고 · 출고로 고른 행, 상품을 보고 있는 기획전에 쓴다.
7. **기획전 「상품 보기」.** 카드가 나타나면 카드 전체가 보이게 스크롤하고 제목에 초점을 준다. 닫기 버튼이 있고, 닫으면 초점이 그 행의 「보기」로 돌아간다.
8. **이미지 올리기.** `input.value = ""`를 `finally`로 옮겨 실패한 뒤에도 같은 파일을 다시 고를 수 있다. 진행 표시는 파일 칸 안의 `role="status"`로 옮겼다.
9. **커서 페이지 표의 정렬.** 더 불러올 행이 남아 있는 동안(`nextCursor`가 있다) 정렬을 끈다. 다 불러오면 다시 켜진다. 끌 때 표에 남은 정렬도 지운다.
10. **오른쪽 패널의 높이.** 확인한 결과 실제로 가려진다: 패널이 화면 높이에서 sticky 자리를 뺀 것보다 길면(1440×700에서 기획전 폼 642px) 아래쪽이 스크롤로도 닿지 않았다. `max-height: calc(100dvh - var(--cm-sticky-top) - var(--ds-space-16))`과 `overflow-y: auto`를 줬다. 1024px 이하(패널이 위로 올라가는 배치)에서는 푼다.
11. **작은 어긋남.** 입고 · 출고 폼에 「그만두기」를 두고 초점을 행의 버튼으로 돌려준다(`focusGridActionSoon`). 초안을 버리면 알림이 "버렸습니다"다(`DisplayText.discarded`). 패널의 안내는 제목 바로 아래 한 자리다(`AdminLayout`의 `panelHint`).
12. **문구.** 확인 창의 제목 · 버튼 · 본문, 빈 표, 섹션 설명, 상품 등록의 placeholder, 더 보기 · 그만두기 · 돌아가기를 `AdminText`로 옮겼다. 전시의 확인 창이 "버리기할까요?"라고 묻던 것은 "버릴까요?"로 고쳤다. 폼 라벨 · 필터 이름 · 표의 머리줄은 옮기지 않았다.
13. **768px 이하의 배송 표.** `rememberNarrow`로 좁은 화면을 알아내 배송 생성 · 연락처 열을 숨긴다(`DsGrid`의 `hiddenKeys` → `hideColumn`). 두 값은 출고 폼의 요약(연락처)과 주문 상세에서 볼 수 있다.

## 하지 않은 것

- 폼 제출 뼈대(`submitted` · `busy` · `failure` · `scope.attempt`) 여덟 벌은 합치지 않았다. 공통 세션이 `rememberSubmit`으로 뺄 수 있는지 보고 있다.
- 분류 섹션의 `AdminLayout`은 `LoadView` 안에 그대로다(위 2).
- 상품 수정 · 가격 변경 · 판매 중지, 행사 · 기획전 수정, 이미지 교체 · 삭제 등 [M4에서 하지 않는 것](../M4-console.md).
- 감사의 지적 가운데 틀린 것은 없어 건너뛴 항목이 없다. 10번(패널 높이)은 추정이었고 띄워서 맞다는 것을 확인했다.

## 공통 세션(1번) 머지 뒤 연결할 자리

- `ui/MoreButton`: 불러오는 동안 `enabled = !loading`으로 끈다. `Button`에 `busy`가 생기면 그것으로 바꾼다.
- 폼의 제출 버튼 여덟(`enabled = !busy`): `CategoryCreateForm` · `CategoryRenameForm` · `ProductCreateForm` · `ReceiptForm` · `ShipForm` · `PromotionCreateForm` · `ExhibitionCreateForm`. `Button.busy`와 `rememberSubmit`이 생기면 옮긴다.
- 목록의 실패(`ListLoadView` · `LoadView`가 `StateBlock`만 놓는다): `LoadView.onRetry`가 생기면 섹션 여섯의 목록에 「다시 시도」를 잇는다. 다시 부를 함수는 `CursorListState.load`다.
- `feature/admin/PanelLoad`의 「다시 시도」는 admin 안에서 따로 만든 것이다. `LoadView.onRetry`가 패널 크기의 변형을 받으면 그쪽으로 합친다.
- 표 안 버튼은 `disabled`만 쓴다. `Button`이 `aria-busy` + `aria-disabled`로 가면 `actionButtonHtml`도 맞춘다.

## 기록

- **`<ds-grid>`가 이미 가진 것을 썼다.** 고른 행은 `rowClass`가 아니라 `current` 프로퍼티다(같은 토큰으로 칠하고 띠까지 그린다). 열 숨기기는 `hideColumn`, 정렬 지우기는 `sorts`다. `resources/ds/`는 고치지 않았다.
- **`CursorListState`는 도메인을 모른다.** 키 함수만 받고, 페이지는 `CursorPage(items, nextCursor)`다. 섹션이 `ProductPage` 같은 응답을 그것으로 바꿔 넘긴다. 재고의 `StockList`는 `CursorPage<StockRow>`로 바뀌어 없어졌다.
- **검증** (2026-12-20): `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과했다(JDK 25). `AdminTest`에 문구 테스트 둘을 더했다(jvm · js). 돌리지 않은 것: `:contract` · `:demo`의 테스트(바꾸지 않았다), 루트 빌드와 서버 테스트.
- **화면을 봤다** (2026-12-20): 산출물을 정적 서버로 띄워 헤드리스 Chrome(CDP)으로 열었다. 더미 모드, 관리자 계정.
  - 섹션 여섯이 1440px · 390px에서 가로 넘침이 없고 콘솔 오류 · 예외가 0이다.
  - 상품: 공개 전 상품의 「공개」가 `aria-label`에 상품 이름을 싣고, 확인 뒤 공개되어 "공개 전" 필터에서 빠진다. 더 불러올 행이 있는 표에는 정렬 머리줄이 없다.
  - 재고: 「입고」를 누르면 행이 `data-current`가 되고 수량 칸에 초점이 간다. 「그만두기」 뒤 초점이 그 행의 「입고」로 돌아가고 표시가 풀린다.
  - 배송: 주문 한 건을 담기 → 주문 → 결제로 만들었다. 「출고」로 행을 고르고, 「그만두기」로 초점이 돌아오고, 송장 번호를 넣어 내면 확인 창이 받는 사람과 송장 번호를 되읽는다. 「돌아가기」면 그대로이고 「출고」면 출고된다. 이어서 배송 완료가 확인을 거쳐 바뀐다. 390px에서 배송 생성 · 연락처 열이 빠지고 1440px로 돌아오면 다시 나온다.
  - 기획전: 「보기」를 누르면 카드 전체가 화면에 들어오고 제목에 초점이 간다. 닫으면 초점이 「보기」로 돌아간다. 초안을 버리면 "버렸습니다"가 뜬다.
  - 패널: 1440×700에서 기획전 패널이 566px로 줄고 안에서 스크롤된다(내용 642px).
- **보지 못한 것.** 요청이 도는 동안 버튼이 꺼진 모습(더미가 바로 답해 꺼진 상태가 화면에 남지 않는다. 로직은 `CursorListState.busy`), 보조 데이터의 실패와 「다시 시도」(더미에서 실패를 만들 길이 없다), 이미지 올리기의 실패 뒤 다시 고르기와 진행 표시, 이벤트 · 기획전의 더 보기(시드가 한 페이지에 다 들어온다), 화면 읽기 프로그램으로 듣기, dark 테마, gateway 모드.
- **화면**: [상품](18-admin-polish/products-desktop.png), [출고 폼과 고른 행](18-admin-polish/ship-form.png), [배송 390px](18-admin-polish/shipments-mobile.png), [기획전의 상품 보기](18-admin-polish/exhibition-products.png).
