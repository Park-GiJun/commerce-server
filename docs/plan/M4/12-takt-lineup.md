# M4-12. 가게 컨셉: 게이밍 주변기기 브랜드 Takt의 라인업

> 근거: [F001 §2 · §3](../../design/F001-core-commerce-loop.md) · [F002](../../design/F002-display-main.md) · [infra/seed/README.md "Takt 라인업"](../../../infra/seed/README.md) · [M4 "화면 기준"](../M4-console.md). 선행: M4-08 · M4-09 · M4-10.
> 끝나면: 가게가 자체 브랜드 Takt의 주변기기만 판다. 처음 데이터 · 더미 시드 · 메인 전시(행사 · 기획전 · 배너 · 판매 집계) · 화면 문구 · 그림이 그 라인업이다. 상품은 묶음으로 계속 더한다.

## 단계

- [x] 1. 라인업: 제품군마다 라인, 이름 규칙, 가격대 (`infra/seed/README.md` "Takt 라인업") (Claude)
- [x] 2. 분류 나무를 다시 짜고(대 3 · 중 11 · 소 24) 옛 분류 · 상품 92개와 그림 91장 · 배너 3장을 지운다 (Claude)
- [x] 3. 묶음 1: 상품 50개 (`catalog.json`, 생성물 `SeedCatalog.kt` · `dev/catalog.sql`) (Claude)
- [x] 4. 메인 전시를 새 라인업으로: 기획전 다섯 · 띠 둘 · 판매 집계 24줄 (`DemoDisplaySeed`), 저장본 `version` 6 (Claude)
- [x] 5. 가게 문구(`ShopText` · `DisplayText` · `index.html`), README와 계획의 컨셉 · 개수 문장 (Claude)
- [x] 6. 상품 그림 59장 (묶음 1의 49장, 묶음 2의 10장) (`client/web/src/jsMain/resources/images/products/<slug>.webp`)
- [x] 7. 배너 그림 세 장 (`images/banners/<name>.webp`)과 기획전의 배너 연결
- [ ] 8. 묶음 2부터: 라인 안의 변형을 늘린다 (묶음마다 아래 기록에 한 줄)

## 확인 기준

- `client/`에서 `./gradlew :demo:allTests :core:allTests`가 통과한다 (`SeedCatalogTest` · `SeedCatalogFileTest` · `SalesRankingTest`).
- `node infra/seed/dev/generate.mjs --check`가 맞다고 답한다.
- `bash infra/seed/seed.sh --dry-run`이 분류 · 상품의 요청을 순서대로 적는다.
- 전시가 가리키는 slug가 모두 `catalog.json`에 있다 (없으면 `DemoSeed.state`가 실패해 `demo`의 테스트가 깨진다).

## 기록

- **컨셉을 바꿨다** (2026-12-13, 사용자 결정). "컴퓨터 주변기기 · 부품 전문점"에서 "게이밍 주변기기 브랜드 Takt의 직영 가게"로. 부품(CPU · 메인보드 · 메모리 · 그래픽카드 · 저장 장치 · 파워 · 케이스 · 냉각)과 모니터 · 허브 · 케이블 분류는 뺐다. 옛 데이터는 사용자가 버려도 된다고 했다. 옛 상품 92개 · 그림 91장 · 배너 3장을 지웠다.
- **레퍼런스는 게이밍 주변기기 브랜드의 구성이다** (사용자가 든 예는 Razer). 가져온 것은 구성뿐이다: 제품군마다 라인 이름, 라인 안의 등급(기본 · Pro)과 변형(배열 · 연결 · 스위치 · 크기). 라인 이름 · 상표 · 로고 · 제품 디자인은 가져오지 않았다. 라인 이름은 Takt(박자)를 따라 음악 · 박자의 말에서 새로 지었다.
- **분류 나무**: 게이밍 기어(키보드 · 마우스 · 마우스패드 · 컨트롤러), 오디오 · 스트리밍(헤드셋 · 스피커 · 마이크 · 웹캠 · 조명), 액세서리(키보드 액세서리 · 마우스 액세서리 · 거치 · 정리). 소분류가 24개인 것은 최신순 첫 화면 20개가 서로 다른 소분류여야 하기 때문이다 (`SeedCatalogTest`). 같은 이유로 상품은 바퀴 단위로 앞 소분류부터 더한다: 처음에 38개(소분류마다 하나~셋)로 짰더니 첫 화면에 소분류가 16개뿐이라 테스트가 실패했고, 모든 소분류를 둘 이상으로 채워 50개로 맞췄다.
- **묶음 1** (50개): Kadenz 6(TKL 리니어 · 풀배열 택타일 · Pro 75% 무선 · Mini 60% · Pad 12키 · Pad 넘버 17키) · Tenuto 2 · Metro 1 · Akzent 2 · Auftakt 1 · Synkope 2 · Fermate 4 · Rondo 2 · Resonanz 2 · Oktave 2 · Motiv 2 · Akkord 4 · Arie 4 · Blende 4 · Coda 12. 소분류마다 둘씩이고 `풀배열 · 텐키리스`와 `대칭형 마우스`만 셋이다. 가격 9,900~329,000원. 품절 `rondo-pro`, 공개 전 `blende-key-light`, 그림을 두지 않는 상품 `coda-grip-tape`.
- **묶음 2** (10개, 합쳐 60개, 2026-12-13): 세 번째 바퀴를 앞 소분류부터 `게이밍 이어폰`까지 채웠다. Kadenz 75% 무선 화이트 · Kadenz Pad 왼손 23키 · Tenuto 풀배열 무선 · Synkope Pro 무선 · Fermate 천 패드 L · Fermate 글라스 화이트 · Rondo 유선 · Resonanz 무선 화이트 · Oktave 유선 화이트 · Motiv Pro 무선 이어폰. 다음 묶음은 `PC 스피커`부터 잇는다. 전시는 그대로다.
- **묶음 3** (12개, 합쳐 72개, 2026-12-13): 세 번째 바퀴의 나머지를 `PC 스피커`부터 `케이블`까지 채웠다. 이제 모든 소분류가 셋이다. Akkord 2.0 화이트 · Akkord Bar Mini · Arie Pro · Arie 쇼크 마운트 · Blende Mini FHD · Blende 모니터 라이트 바 · Coda 택타일 스위치 36개 · 마우스 손목 받침 · PTFE 피트 · 듀얼 충전 독 · 헤드셋 스탠드 화이트 · 코일 케이블 USB-C 화이트. 그림 12장을 함께 넣었고 그중 둘(헤드셋 스탠드 화이트 · PTFE 피트)은 모양이 설명과 달라 다시 만들었다. 다음 묶음은 네 번째 바퀴를 `풀배열 · 텐키리스`부터 잇는다. 묶음 3부터는 [#51](https://github.com/Park-GiJun/commerce-server/pull/51)이 머지된 뒤의 새 PR이다.
- **묶음 4** (10개, 합쳐 82개, 2026-12-13): 네 번째 바퀴를 `풀배열 · 텐키리스`부터 `무선 헤드셋`까지 채웠다. Kadenz TKL 무선 택타일 · Kadenz Pro Mini 60% · Kadenz Pad 다이얼 · Tenuto TKL 무선 화이트 · Akzent 무선 화이트 · Synkope Mini 무선 · Fermate 천 패드 XXL 그레이 · Fermate 알루미늄 패드 · Rondo 무선 화이트 · Resonanz Pro 무선 ANC 화이트. 그림 10장을 함께 넣었고 하나(천 패드 XXL 그레이)는 모양이 깨져 다시 만들었다. 다이얼 패드는 그림의 키가 다섯이라 설명을 다섯으로 맞췄다. 그림 생성은 PC의 메모리가 모자라 8장에서 한 번 끊겼다가 이어서 했다. 다음 묶음은 `유선 헤드셋`부터 잇는다.
- **묶음 5** (14개, 합쳐 96개, 2026-12-13): 네 번째 바퀴의 나머지를 `유선 헤드셋`부터 `케이블`까지 채웠다. 이제 모든 소분류가 넷이다. Oktave USB 7.1 화이트 · Motiv 무선 이어폰 화이트 · Akkord 2.1 · Akkord Bar 화이트 · Arie USB 화이트 · Arie 데스크 스탠드 · Blende FHD 60 화이트 · Blende 라이트 스트립 2m · Coda PBT 키캡 세트 화이트 · 손목 받침 75% · 마우스 번지 화이트 · 무선 충전 독 화이트 · 듀얼 헤드셋 스탠드 · USB-C 케이블 2m. 그림 14장을 함께 넣었고 셋을 다시 만들었다(글자 자국이 나온 Akkord 2.1 · Arie USB 화이트, 모양이 설명과 다른 손목 받침 75%). 그림은 PC의 메모리 사정으로 서너 장씩 짧게 끊어 만들었다. 다음 묶음은 다섯 번째 바퀴를 `풀배열 · 텐키리스`부터 잇는다. 묶음 5부터는 [#55](https://github.com/Park-GiJun/commerce-server/pull/55)가 머지된 뒤의 새 PR이다.
- **묶음 6** (10개, 합쳐 106개, 2026-12-13): 다섯 번째 바퀴를 `풀배열 · 텐키리스`부터 `무선 헤드셋`까지 채웠다. Kadenz 풀배열 무선 화이트 · Kadenz 65% 무선 · Kadenz Pad 24키 · Tenuto Pro 75% 무선 · Akzent Mini 무선 · Synkope 버티컬 무선 · Fermate 천 패드 M 컨트롤 · Fermate 글라스 M · Rondo 모바일 · Resonanz 오픈형 무선. 그림 10장을 함께 넣었고 셋을 다시 만들었다(실제 콘솔 패드와 닮게 나온 Rondo 모바일, 버티컬 모양이 아닌 Synkope 버티컬, 무선인데 케이블이 달린 Resonanz 오픈형). 다음 묶음은 `유선 헤드셋`부터 잇는다. 묶음 6부터는 [#56](https://github.com/Park-GiJun/commerce-server/pull/56)이 머지된 뒤의 새 PR이다.
- **묶음 7** (14개, 합쳐 120개, 2026-12-13): 다섯 번째 바퀴의 나머지를 `유선 헤드셋`부터 `케이블`까지 채웠다. 이제 모든 소분류가 다섯이다. Oktave 유선 그레이 · Motiv 유선 3.5mm · Akkord Mini 2.0 화이트 · Akkord Bar Mini 화이트 · Arie Mini 화이트 · Arie 붐 암 화이트 · Blende Pro 4K 화이트 · Blende 키 라이트 Mini · Coda 저소음 리니어 스위치 36개 · 손목 받침 TKL 월넛 · 그립 테이프 화이트 · 충전 스탠드 Rondo 화이트 · 듀얼 헤드셋 행어 · 코일 케이블 USB-C 그레이. 그림 14장을 함께 넣었고 다시 만든 것은 없다. 다음 묶음은 여섯 번째 바퀴를 `풀배열 · 텐키리스`부터 잇는다. 묶음 7부터는 [#57](https://github.com/Park-GiJun/commerce-server/pull/57)이 머지된 뒤의 새 PR이다.
- **운영에 들어간 뒤로는 있는 상품의 번호 · 이름 · slug를 바꾸지 않는다** (2026-12-13). 묶음 6까지의 106개가 홈서버에 dev 시드의 번호로 들어갔다. 묶음 7을 넣은 뒤 `dev/catalog.sql`의 `P0001`~`P0106` 행이 그대로인 것을 diff로 봤다.
- **화면을 봤다** (2026-12-13, 묶음 3까지 들어간 상태): `client/`의 `:web:jsBrowserDistribution`이 통과하고(`commerce-console.js` 약 1.47MiB) 산출물의 `images/products`에 71장 · `images/banners`에 3장이 들어간다. 산출물을 정적 서버로 띄워 헤드리스 Chrome(CDP)으로 메인을 1440px · 390px에서 열었다: 띠, 배너 "Kadenz 출시 기념전"(1 / 3), 분류 바로가기, 기획전 셋과 앞 상품 넷씩, 실시간랭킹 9줄, 인기상품 10개가 새 라인업으로 나온다. 그림 32개 가운데 깨진 그림 0, 콘솔 오류 · 예외 0, 390px에서 가로 넘침 없음(`scrollWidth` 390). 화면: [메인](12-takt-lineup/main-desktop.png) · [메인 390px](12-takt-lineup/main-mobile.png)(위쪽 3,000px). 보지 못한 것: 배너 2 · 3번째 장, 기획전 상세, 전체 상품 목록 · 검색 · 상세, 관리자 화면, dark 테마, 그리고 이전 단계의 시나리오(M4-08의 33건 · M4-09의 41건) 재실행.
- **전시**: 기획전 "Kadenz 출시 기념전"(8개) · "마우스 주간"(8개) · "방송 시작 세트"(8개)가 노출 중이고, "헤드셋 · 이어폰 모음전"은 사흘 뒤 시작, "패드로 즐기는 게임"은 공개 전이다. 띠는 끝난 "Takt가 문을 열었습니다 …"와 노출 중인 "마우스 주간 · Akzent 무선은 한 대만 담아도 배송비가 없습니다"(Akzent 무선 119,000원 ≥ 무료 배송 기준 50,000원). 인기 1위는 `kadenz-tkl-linear`다. 전시 데이터의 형식(F002)은 바꾸지 않았다.
- **저장본 `version`을 6으로 올렸다.** 옛 시드로 만든 브라우저 저장본을 버린다.
- **그림** (2026-12-13): 상품 59장과 배너 3장(`kadenz-launch` · `mouse-week` · `stream-setup`)을 FLUX.2-klein-9B(비상업 라이선스)로 만들었다. 상품은 512px을 256px webp(품질 80)로, 배너는 1280×448 webp(품질 82)로 넣었다. 오른쪽에 물건을 두고 왼쪽을 비워 그렸고 제목은 HTML이 얹는다. 상품은 무광 검정에 청록 포인트로 맞췄고 화이트 모델 넷만 흰색이다. 원본 PNG와 프롬프트는 저장소에 두지 않는다.
- **그림마다 눈으로 보고 12장을 다시 만들었다.** 버튼에 실제 콘솔과 닮은 기호가 나온 게임패드 셋, 이어컵 · 마우스 · 패드에 로고처럼 보이는 무늬가 나온 것(Oktave 둘 · 배너 `mouse-week`), 키캡에 글자가 나온 배너 `kadenz-launch`, 뒤에 모니터가 같이 나온 사운드바, 배열이 이름과 다른 키보드 넷(Metro 풀배열 · Tenuto TKL · Tenuto 풀배열 · Kadenz Pad 왼손). 프롬프트에 실제 브랜드 이름은 넣지 않았다.
- **그림 서버의 장비가 꺼져 있던 동안**에는 상품의 `imageUrl`을 `null`로 두고 배너 없이 커밋했다(묶음 1 · 2의 커밋). 그 두 커밋에서는 `images/products` · `images/banners` 폴더가 없어 `infra/seed/images.sh`가 멈춘다. `SalesRankingTest`의 배너 기대는 시드에서 세도록 고쳐 두 상태 모두 통과한다.
- **설계 문서는 고치지 않았다.** F002 §8.1의 예시 문장이 "컴퓨터 주변기기 · 부품 가게라면 … 조립 PC 입문 기획전"이다. 예시일 뿐이라 두었다.
