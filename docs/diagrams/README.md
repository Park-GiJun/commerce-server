# 설계 그림

설계 문서를 그림으로 옮긴 것이다. **정본은 `docs/design/F001` · `F002`와 `docs/adr/`이고, 그림은 그것을 그린 것이다.** 그림과 문서가 어긋나면 문서가 맞고 그림을 고친다.

| 무엇 | 어디 |
|---|---|
| 원본 (손으로 고치는 것) | `docs/diagrams/src/<묶음>/<slug>.<종류>.json` |
| 묶음의 이름 · 순서 | `docs/diagrams/groups.json` |
| 목록 페이지의 스타일 | `docs/diagrams/index.css` |
| 만드는 스크립트 | `docs/diagrams/build.mjs` |
| 결과물 (생성물, 고치지 않는다) | `client/web/src/jsMain/resources/design/` |
| 보는 곳 | 콘솔 상단의 「설계」 → `/design/` |

그림은 [Archify](https://github.com/tt-a1i/archify)(3.4.0에서 확인)로 만든다. **Archify는 이 저장소에 넣지 않는다.** 저장소 밖에 받아 두고 경로를 넘긴다.

## 다시 만들기

```bash
git clone --depth 1 https://github.com/tt-a1i/archify.git <저장소 밖의 폴더>
node docs/diagrams/build.mjs --archify <그 폴더>/archify/bin/archify.mjs
```

- 경로는 환경 변수 `ARCHIFY_CLI`로도 줄 수 있다.
- `--only <slug>`(여러 번)는 그 그림만 다시 만든다. 목록은 원본 전체로 다시 쓴다.
- `--index-only`는 그림을 만들지 않고 목록만 다시 쓴다 (묶음 이름 · 스타일을 고쳤을 때).
- 헤드리스 검사에 Chrome 이 필요하다 (`archify doctor`로 확인한다).
- 22장에 1분 반쯤 걸린다. 같은 원본과 같은 Archify 버전이면 결과물이 바이트까지 같다. Archify 버전을 올리면 뷰어(`_shared/viewer-<해시>.*`)와 모든 그림이 바뀐다.

스크립트가 하는 일:

1. 원본마다 `archify finalize <종류> <원본> <결과> --quality showcase --repo-root <저장소>`를 돌린다. 스키마 · 배치 · 글자 예산 · 근거의 줄 번호 · 헤드리스 브라우저 검사를 모두 통과해야 한다. 하나라도 떨어지면 진단을 찍고 멈추며 목록은 고치지 않는다.
2. 그림마다 똑같이 들어 있는 뷰어의 스크립트와 스타일을 `design/_shared/`로 빼고 링크로 바꾼다 (아래 "크기").
3. 그림의 밝기 설정이 아직 없으면 콘솔의 것(`commerce-theme`, 없으면 콘솔의 기본인 밝은 화면)을 물려준다. 그림 안에서 바꾼 뒤에는 그 값이 남는다.
4. 원본의 `meta.title` · `meta.subtitle` · 근거 문서로 목록 `index.html`을 쓴다.
5. 원본이 없어진 그림과 쓰지 않는 공유 파일을 지운다.

## 그림을 더하는 법

1. **근거부터 찾는다.** 그릴 것이 적힌 문서 · 코드 · 설정의 줄 번호를 적어 둔다. 근거가 없는 선은 긋지 않는다. 설계와 구현이 다르면 카드나 꼬리말로 드러낸다 (예: "설계와 구현" 카드).
2. 종류를 고른다. 파일 이름의 `<종류>`가 Archify 의 종류다.

   | 종류 | 쓰는 곳 | 여기서 쓴 예 |
   |---|---|---|
   | `architecture` | 구성 요소와 선 | `overview/system` · `infra/deploy-network` |
   | `sequence` | 시간 순서의 요청 · 이벤트 | `flow/order-flow` |
   | `lifecycle` | 상태 전이 | `state/order-lifecycle` |
   | `erd` | 표와 관계 | `data/erd-catalog` |
   | `tree` | 계층 | `overview/service-internals` |

   그 밖의 종류(`workflow` · `dataflow` · `timeline` · `waterfall` · `class`)도 스크립트는 받는다. `dataflow`는 한 단계에 다섯 줄까지라 토픽 열하나는 `architecture`의 손 배치로 그렸다.
3. 가까운 그림의 원본을 복사해 `src/<묶음>/<slug>.<종류>.json`으로 두고 고친다. 지킬 것:
   - `meta.output`은 `<slug>.html`, `meta.locale`은 `ko`, `meta.quality_profile`은 `showcase`, `meta.feedback_links`는 `false`.
   - 목록으로 돌아가는 길: `meta.parentHref: "index.html"`. `erd` · `tree`는 그 칸이 없어 `meta.return: { "href": "index.html", "label": "설계 그림 목록" }`을 쓴다.
   - 요소마다 `sources`, 선마다 `citations`에 `{ "path", "line", "end_line" }`을 단다. 경로는 저장소 루트 기준이다.
   - `meta.repository.revision`은 줄 번호를 읽은 커밋이다. 저장소가 공개라 근거가 GitHub 의 그 줄로 이어진다.
   - 다른 그림으로 내려가는 길은 요소의 `drilldowns: [{ "href": "<slug>.html", "label": "…" }]`.
   - 호스트 IP · 계정명 · 시크릿을 적지 않는다. 저장소에 적힌 컨테이너 이름 · 포트는 된다.
4. 새 묶음이면 `groups.json`에 더한다. 없는 묶음은 폴더 이름으로 목록 끝에 붙는다.
5. `node docs/diagrams/build.mjs --only <slug>`로 만들고, 떨어지면 진단의 "고치는 길"을 따른다. 자주 걸리는 것:
   - 글자 예산: 한글은 한 글자가 2단위다. 선의 글자 36, 꼬리말 48, 꼬리표 16 단위.
   - `sequence`의 `note`는 폭이 좁아 여러 줄로 접힌다. `note`를 단 메시지 다음은 80~90px 띄운다.
   - `architecture`의 자동 배치에서 선이 많아 겹치면 `pos` · `size`로 손 배치를 하거나 그림을 나눈다.
   - `erd`는 자기 자신을 가리키는 관계를 그리지 못한다. 카드에 적는다.
6. **결과를 열어 눈으로 본다.** 검사를 통과해도 선이 한데 몰리거나 글자가 읽히지 않을 수 있다.
7. 원본과 결과물을 같이 커밋한다.

## 문서가 바뀌었을 때

근거는 줄 번호다. 문서를 고쳐 줄이 밀리면 근거가 다른 줄을 가리킨다. `finalize`는 줄이 파일 안에 있는지만 보고 내용이 맞는지는 보지 않는다. 그림이 가리키는 절을 고쳤으면 그 그림의 줄 번호와 `meta.repository.revision`을 함께 고치고 다시 만든다.

## 크기

Archify 가 내는 HTML 은 장마다 뷰어를 통째로 담아 1.2MB 쯤이다 (스크립트 654KB · 스타일 310KB · 글꼴 130KB · 그림 자체). 22장이면 27MB 다. 뷰어의 스크립트와 스타일은 모든 그림이 같으므로 내용 해시를 붙인 파일 한 벌로 빼고(`_shared/viewer-<해시>.js` · `.css`) 그림은 그것을 가리킨다. 장당 230~320KB, 전체 6.7MB 가 된다. 콘솔의 nginx 가 gzip 으로 보내므로 받는 크기는 그림 한 장에 140KB 쯤, 뷰어 스크립트는 처음 한 번 180KB 다.

글꼴 `<style id="archify-fonts">`는 내보내기(SVG · PNG)가 id 로 읽어 가므로 그림 안에 남긴다.
