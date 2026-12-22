# M4-21. 관리자 화면: 공통 부품 연결과 문구 옮기기

> 근거: [client/README.md](../../../client/README.md) "공통 부품 쓰는 법" · "규칙" · [M4-15](15-ui-foundation-a11y.md) · [M4-18 "공통 세션(1번) 머지 뒤 연결할 자리"](18-admin-polish.md). 선행: M4-15 · M4-18.
> 끝나면: 관리자 폼 일곱과 목록 여섯이 M4-15의 공통 부품을 쓰고, `feature/admin/` 안에 한글 리터럴이 남지 않는다. 새 기능은 없고 화면에 보이는 글자는 한 군데(이미지 크기 단위)만 바뀐다.

콘솔 후속 셋(A 탐색 · 셸, B 구매 흐름, C 관리자) 가운데 관리자 몫이다. 이 단계가 가진 파일은 `feature/admin/` 전체, `core`의 `AdminText`와 새 `AdminLabelText`, 이 단계 파일이다. `web/ui/` · `web/shell/` · `web/app/` · 다른 text 파일 · `docs/plan/M4-console.md` · `client/README.md`는 고치지 않았다.

## 단계

- [x] 1. (가) 연결: 폼 일곱의 `rememberSubmitState` · `Button(busy)`, 목록 여섯의 `onRetry`, `PanelLoad`, 이미지 크기 안내 (Claude)
- [x] 2. (나) 문구: `feature/admin/`의 한글 리터럴을 `AdminLabelText`로 (Claude)
- [x] 3. 확인과 화면 보기 (Claude)

## 확인 기준

- `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과한다.
- `feature/admin/`에서 `[가-힣]`을 찾으면 나오는 것이 없다.
- 산출물을 띄웠을 때 관리자 섹션 여섯의 제목 · 표의 머리줄 · 필터 · 폼 라벨이 옮기기 전과 같은 글자로 나오고 콘솔 오류가 없다.

## 한 것

### (가) 연결

1. **폼 제출.** `CategoryCreateForm` · `CategoryRenameForm` · `ProductCreateForm` · `ReceiptForm` · `ShipForm` · `PromotionCreateForm` · `ExhibitionCreateForm`의 손으로 쓴 뼈대(`submitted` · `busy` · `failure` · `scope.attempt`)를 `rememberSubmitState`로 바꿨다. 대상이 바뀌면 상태가 새로 잡히도록 이름 변경 · 입고 · 출고는 대상의 ID를 키로 준다. 제출 버튼은 `enabled = !busy` 대신 `Button(busy = submit.busy)`다. `ProductCreateForm`은 그림을 올리는 동안 끄는 `enabled = !uploading`을 함께 둔다. `ShipForm`의 출고 확인(M4-18)은 그대로다.
2. **목록의 다시 시도.** 상품 · 배송 · 이벤트 · 기획전은 `ListLoadView(onRetry = retry::again)`, 재고 · 분류는 `LoadView(onRetry)`다. `rememberRetry`의 `turn`이 바뀌면 `CursorListState.load`를 다시 부른다.
3. **보조 데이터.** 상품 화면의 분류, 기획전 화면의 공개 상품을 `rememberLoad(retry.turn)`으로 읽는다. `PanelLoad`는 패널 크기의 꼴(제목 한 줄 + 오류 + 작은 버튼)을 남기고 다시 시도의 문구 · 아이콘만 공통 부품과 같게 맞췄다(`ErrorText.RETRY`, `refresh-cw`).
4. **이미지 크기 안내.** `AdminText.IMAGE_FILE_HINT`(상수 "2MB")를 `AdminText.imageFileHint`로 바꿔 `CommerceRules.IMAGE_FILE_MAX_BYTES`에서 만든다. 화면의 글자가 "2MB까지"에서 "2MiB까지"로 바뀐다(F001 · `ErrorText`와 같다).

### (나) 문구

- 새 파일 `core`의 `text/AdminLabelText`에 폼 라벨 · 표의 열 제목 · 목록의 `aria-label` · 필터 칩 묶음의 이름 · 패널 제목 · 제출 버튼 · 안내를 옮겼다. 이름이나 수를 끼우는 문구는 함수다(`pageTitle` · `createsDepth` · `createDepth` · `newNameOf` · `count` · `moveUp` · `moveDown` · `remove` · `productsOf`).
- `AdminText`는 그대로 두고(확인 창 · 빈 상태 · 토스트 · 규칙 문구) 라벨만 새 파일로 나눴다.
- 글자는 바꾸지 않았다. 고친 오타 · 어색한 문구는 없다.
- 섹션 탭의 이름(분류 · 상품 · 재고 · 배송 · 이벤트 · 기획전)과 섹션 설명은 M4-18 전부터 `core`에 있다(`AdminSection.label`, `AdminText.*_SUB`, `DisplayText`). 필터 칩의 낱말은 `AdminText.ALL`과 상태 문구 함수에서 온다.

## 하지 않은 것

- **`ui/MoreButton`의 busy.** 불러오는 동안 `enabled = !loading`으로 꺼질 뿐 `Button(busy)`를 쓰지 않는다. `web/ui/`는 A 세션의 것이라 고치지 않았다. 고칠 자리는 `MoreButton`의 한 줄이다(`enabled = !loading` → `busy = loading`).
- **`PanelLoad`를 `LoadView`로 합치기.** `LoadView`의 실패는 화면 크기의 `StateBlock`이라 패널 안에 넣으면 폼 자리를 다 차지한다. `LoadView`가 패널 크기의 변형을 받게 되면 합친다.
- **표 안 버튼의 `aria-busy`.** `actionButtonHtml`은 `ui/GridHtml`에 있어 `disabled` 그대로다.
- **`AdminSection.label`을 text로 옮기기.** `core/nav/Route.kt`에 있고 셸도 쓴다. 이 단계의 파일이 아니다. `Route.title`의 "관리자 · "와 `AdminLabelText.pageTitle`이 같은 글자를 따로 가진다.
- **중복 합치기.** 아래 목록은 그대로 뒀다.

## 다른 text 파일과 겹치는 낱말

master(1b964fb) 기준이다. A · B 세션이 옮긴 뒤 더 생길 수 있다.

- "전체": `AdminText.ALL` · `OrderText` · `SupportText`
- "돌아가기": `AdminText.BACK` · `OrderText`
- "상품": `AdminLabelText.PRODUCT` · `ShopText` · `AdminSection.PRODUCTS.label`
- "다시 시도": 따로 두지 않고 `ErrorText.RETRY`를 쓴다
- "더 보기"(`AdminText.MORE`) · "닫기"(`AdminText.CLOSE`) · "그만두기"(`AdminText.STOP`)는 지금 `AdminText`에만 있다. A · B가 같은 낱말을 옮기면 겹친다.
- `AdminLabelText` 안에서는 같은 글자를 한 상수로 썼다: "가격(원)" · "주문 번호" · "받는 사람" · "연락처" · "주소" · "송장 번호" · "제목" · "자리"는 폼 라벨과 열 제목이 함께 쓴다.

## A 세션이 반영할 것

- `docs/plan/M4-console.md`의 단계 표에 M4-21 한 줄.
- `client/README.md`: 관리자 문구의 자리가 `AdminText`(확인 · 빈 상태 · 알림 · 규칙)와 `AdminLabelText`(라벨 · 열 제목 · 제목)로 나뉜 것.
- `ui/MoreButton`의 `busy`(위 "하지 않은 것").

## 기록

- **이어받은 작업이다.** 앞 세션이 (가)를 커밋하고 (나)를 작업 트리에 남긴 채 끊겼다. 이어받아 (가)를 목록과 대조했고 빠진 것이 없었다. (나)는 `AdminLabelText.createsDepth`의 문자열 템플릿이 `$depth을`로 적혀 컴파일되지 않았다(`${depth}을`로 고쳤다). 그 밖에는 옮긴 글자를 diff로 한 줄씩 대조했고 달라진 것이 없다.
- **검증** (2026-12-22): `client/`에서 `./gradlew :core:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과했다(JDK 25). `AdminTest`에 테스트 둘을 더했다(이미지 크기 안내, 끼우는 라벨). `feature/admin/`의 `[가-힣]` 검색 결과는 0줄이다. 돌리지 않은 것: `:contract` · `:demo`의 테스트(바꾸지 않았다), 루트 빌드와 서버 테스트.
- **화면을 봤다** (2026-12-22): 산출물을 임의 포트의 정적 서버로 띄워 헤드리스 Chrome(CDP)으로 열었다. 더미 모드, 관리자 계정.
  - 섹션 여섯이 1440px · 390px에서 가로 넘침이 없고 콘솔 오류 · 예외가 0이다.
  - 제목("관리자 · 상품" …), 관리자 메뉴의 `aria-label`, 필터 묶음의 이름, 표의 머리줄, 목록의 `aria-label`, 패널 제목, 폼 라벨 · 안내, 제출 버튼("대분류 만들기" · "공개 전 상태로 등록" · "초안으로 만들기")이 옮기기 전의 글자로 나온다. `undefined` · 풀리지 않은 템플릿은 없다.
  - 관리자가 아닌 계정의 세션으로 열면(더미가 403을 준다) 목록 여섯에 "불러오지 못했습니다"와 「다시 시도」가, 상품 화면의 패널에 "분류를 불러오지 못해 상품을 등록할 수 없습니다"와 「다시 시도」가 나온다. M4-18에서 보지 못한 실패 모습이다.
- **보지 못한 것.** 「다시 시도」를 눌러 다시 불러오는 것(403은 다시 해도 403이다. 로직은 `rememberRetry.turn`), 제출 버튼의 busy 모습(더미가 바로 답한다), 폼을 실제로 내 보는 것(문구만 옮겨 M4-18의 확인을 되풀이하지 않았다), 이름 변경 · 입고 · 출고 폼의 라벨(행을 골라야 나온다. 글자는 diff로 대조했다), 화면 읽기 프로그램, dark 테마, gateway 모드.
