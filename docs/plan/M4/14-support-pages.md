# M4-14. 고객 지원 화면: 공지사항 · 자주 묻는 질문 · 고객센터

> 근거: [F001 §2](../../design/F001-core-commerce-loop.md)(글이 맞춰야 하는 판매 규칙) · [ADR-0011](../../adr/0011-console-client-kmp-compose-html.md) · [client/README.md](../../../client/README.md) "콘솔만의 용어" · [M4 "화면 기준"](../M4-console.md). 선행: M4-04 · M4-12.
> 끝나면: 콘솔에 공지사항(목록 · 상세), 자주 묻는 질문(분류 · 찾기 · 펼침), 고객센터 화면이 있고 꼬리말의 링크로 들어간다. 글은 Takt 가게가 실제로 하는 것과 맞는다. 백엔드는 만들지 않는다.

## 단계

- [x] 1. `core`: 모델(`Notice` · `Faq`와 분류), 포트 `SupportApi`, 규칙 `SupportRules`(공지 순서 · 질문 찾기), 주소(`Route`의 `/support` · `/notices` · `/notices/{noticeId}` · `/faq`, `FaqParams`), 문구 `SupportText` (Claude)
- [x] 2. `demo`: 고정 시드 `DemoSupportSeed`(공지 7 · 질문 24)와 `DemoSupportApi` (Claude)
- [x] 3. `web`: `feature/support`의 화면 넷과 조각, 꼬리말 `ShellFoot`, CSS (Claude)
- [x] 4. `client/README.md`(화면 · 모듈 · 구조 · 콘솔만의 용어), 확인과 스크린샷 (Claude)

## 확인 기준

- `client/`에서 `./gradlew :core:allTests :demo:allTests :web:checkStructure`가 통과한다 (`SupportTest` · `SupportSeedTest`).
- `:web:jsBrowserDistribution`이 통과하고, 산출물을 띄웠을 때 네 화면이 1440px · 390px, light · dark에서 가로 넘침 없이 나온다.
- 자주 묻는 질문의 펼침이 버튼 + `aria-expanded`이고 키보드(Tab · Enter · Space)로 움직인다.

## 기록

- **범위는 콘솔까지다** (2026-12-13, 사용자 요청 "화면에 공지사항 / FAQ / 고객센터도 만들어줘"). 공지 · 질문 · 문의를 가진 서비스가 없고 F001 · F002에도 없다. 설계 문서 · ADR은 새로 쓰지 않았다. 관리자가 글을 고치는 화면과 1:1 문의 쓰기는 넣지 않았다(저장할 곳이 없다). 고객센터의 "1:1 문의"는 "준비 중입니다"로 적는다.
- **데이터는 포트 뒤에 둔다.** 화면은 `Backend.support`(`SupportApi`)만 부르고, 구현은 고정 시드를 돌려주는 `DemoSupportApi` 하나다.
- **모드와 무관하게 보인다.** 전시는 gateway 모드에서 `UnconnectedDisplayApi`가 "연결되지 않았습니다"를 놓지만, 고객 지원은 그 방식을 따르지 않았다. 이 영역은 연결할 백엔드가 아예 없고, 운영 콘솔(`mixed`)에서 안내 글이 비면 화면을 만든 뜻이 없기 때문이다. 그래서 `Backend.support`는 `demo` · `mixed` · `gateway` 모두 `DemoSupportApi`다. 백엔드가 생기면 `SupportApi`의 HTTP 구현을 더하고 `Backend`에서 모드로 가른다.
- **저장본에 넣지 않았다.** 글은 고정이고 사용자가 바꾸는 것이 없어 `DemoState`에 넣지 않았다. `DemoState.VERSION`은 그대로다(다른 브랜치가 올리는 값과 겹치지 않는다).
- **글은 판매 규칙의 값으로 적는다.** 배송비 3,000원 · 무료 배송 기준 50,000원 · 결제 시한 30분 · 유예 5분 · 카드 16자리와 끝 네 자리 · 거절되는 끝자리 `0000` · `9999` · 장바구니 1~99개 · 20가지는 문장에 숫자를 박지 않고 `CommerceRules`에서 끼워 넣는다. 내용이 맞춘 F001 §2의 줄: 배송비, 결제 시한, 결제(거절 뒤 다시), 모의 PG, 취소(결제 전에만, 결제 후 취소 · 환불은 M2), 재고 예약(한 줄이라도 모자라면 전체 거절, 모자란 상품 표시), 장바구니, 주문(장바구니 전체), 가격 고정, 배송(관리자가 출고 · 완료), 수수료 · 세금 · 쿠폰 없음, 늦은 승인(§8.3).
- **콘솔의 지금 상태에 기대는 글이 셋 있다.** "회원 가입은 어떻게 하나요?"(가입 없이 이메일만), "다른 기기에서 로그인하면 주문 내역이 보이지 않아요"와 공지 "장바구니와 주문 내역은 지금 쓰는 브라우저에 저장됩니다"(더미 저장본)는 로그인 · 주문이 더미인 `demo` · `mixed`에서만 맞다. M4-06의 남은 단계로 로그인 · 주문이 gateway에 이어지면 이 셋을 고치거나 뺀다.
- **가상의 값임을 드러냈다.** 문의 안내의 운영 시간과 이메일(`help@takt.example`, 예약된 `.example`)은 "가상의 값이고 실제로 닿지 않습니다"라는 문장 아래에 둔다. 전화번호 · 주소 · 사업자 정보는 만들지 않았다. 글에 전화번호 꼴과 링크가 없는지는 `SupportSeedTest`가 본다.
- **공지의 날짜는 고정이다.** 전시 시드처럼 지금 시각에서 계산하지 않고 2026-12-01 ~ 12-13의 UTC 자정으로 적었다(`DemoSupportSeed.utcMillis`, 공통 모듈에서 날짜 API를 쓸 수 없어 계산한다).
- **들어가는 길은 꼬리말이다.** 머리말과 상단 분류 줄은 다른 작업(`wt-console-exhibition-layout`)이 고치고 있어 건드리지 않았다. 꼬리말을 `shell/ShellFoot.kt`로 빼고 `Shell.kt`에서는 꼬리말 블록을 그 호출 한 줄로 바꿨다(import 둘 삭제). 상단 메뉴(`MenuItem`)에는 더하지 않았다.
- **자주 묻는 질문의 분류 · 검색어는 주소에 있다** (`/faq?category=SHIPPING&q=배송비`). 주문 내역의 상태 필터와 같은 칩(`FilterChips`)을 쓴다. 찾기는 질문과 답에서 낱말이 모두 든 것을 고르고 대소문자를 가리지 않는다.
- **검증** (2026-12-13): `client/`에서 `./gradlew :core:allTests :demo:allTests :web:checkStructure :web:jsBrowserDistribution`이 통과했다(JDK 25). 새 테스트는 `SupportTest` 12건 · `SupportSeedTest` 9건이고 jvm · js 둘 다로 돈다. 돌리지 않은 것: `:contract`의 테스트(바꾸지 않았다), 루트 빌드와 서버 테스트.
- **화면을 봤다** (2026-12-13): 산출물을 정적 서버로 띄워 헤드리스 Chrome(CDP)으로 열었다. 14장 모두 가로 넘침이 없고(`scrollWidth` = 창 너비) 콘솔 오류 · 예외가 0이다. 첫 질문에 초점을 두고 Enter를 누르면 `aria-expanded`가 `true`가 되고 답의 `hidden`이 풀리며 초점이 버튼에 남는다. Space로 다시 접히고 Tab은 다음 질문으로 간다. "배송" 칩을 누르면 `/faq?category=SHIPPING`에 질문 4개, 거기서 "배송비"를 찾으면 1개다. 꼬리말의 "공지사항"에서 첫 공지로 들어가 상세가 열린다. `?backend=gateway` · `?backend=mixed`에서도 공지 7 · 질문 24가 나온다. 보지 못한 것: 실제 gateway를 띄운 상태의 `mixed`(분류 줄이 채워진 모습), 화면 읽기 프로그램으로 듣기, 768px 근처의 중간 너비, 다른 화면의 회귀(꼬리말만 바뀌었다).
- **master를 합쳤다** (2026-12-13): 그 사이 머지된 메인 배치([#67](https://github.com/Park-GiJun/commerce-server/pull/67))가 단계 번호 13을 써서 이 단계를 14로 옮겼다. `styles.css`와 `M4-console.md`가 충돌해 양쪽을 모두 남겼다. `styles.css`는 처음 풀 때 메인 배치의 `@media` 블록을 닫는 `}`가 빠져 고객 지원 CSS가 그 안으로 들어갔고, 화면을 다시 찍다가 발견해 고쳤다(합친 파일의 줄이 master의 줄 + 이 브랜치가 더한 줄과 같은지 대조했다). 합친 상태에서 위의 테스트 · 빌드 · 화면 확인을 다시 돌렸고 결과가 같다. 스크린샷은 합친 뒤(상단 분류 줄에 인기상품 순위 띠가 있다)의 것이다.
- **화면**: [고객센터](14-support-pages/support-desktop.png) · [390px](14-support-pages/support-mobile.png) · [dark](14-support-pages/support-dark-desktop.png), [공지사항](14-support-pages/notices-desktop.png) · [390px](14-support-pages/notices-mobile.png) · [dark](14-support-pages/notices-dark-desktop.png), [공지 상세](14-support-pages/notice-desktop.png) · [390px](14-support-pages/notice-mobile.png) · [없는 공지](14-support-pages/notice-gone-desktop.png), [자주 묻는 질문](14-support-pages/faq-desktop.png) · [390px](14-support-pages/faq-mobile.png) · [dark 390px](14-support-pages/faq-dark-mobile.png) · [분류 + 찾기](14-support-pages/faq-search-desktop.png) · [찾는 질문 없음](14-support-pages/faq-empty-desktop.png).
- **백엔드로 옮길 때** (메모, 결정 아님): 공지 · 질문은 사람이 만들고 고치는 표라 감사 컬럼을 둔다(ADR-0016). 가질 곳의 후보는 `display`(가게가 올려 보여 주는 글이라는 점에서 행사 · 기획전과 닮았다) 또는 새 서비스이고, 1:1 문의는 회원 · 주문과 얽히고 상태가 있어 따로 따져야 한다. 정하려면 F002 또는 새 설계 문서와 ADR이 먼저다.
