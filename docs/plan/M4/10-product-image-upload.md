# M4-10. 상품 이미지 올리기와 이미지 저장소

> 근거: [ADR-0013](../../adr/0013-product-image-upload-object-storage.md) · [F001 §2 · §5.2 · §6](../../design/F001-core-commerce-loop.md) · [infra/storage/README.md](../../../infra/storage/README.md) · [M4 "화면 기준"](../M4-console.md). 선행: M4-05 · M4-08 · M4-09.
> 끝나면: 관리자의 상품 등록 폼에서 그림 파일을 골라 올릴 수 있고(더미), 올리는 API의 계약이 문서와 콘솔의 포트에 있다. 로컬에 이미지 저장소가 뜨고 시드 그림이 들어가며, 운영에 넣을 설정과 스크립트가 저장소에 있다. 메인 배너가 그린 그림이다.

## 단계

- [x] 1. ADR-0013, F001(§2 · §3 · §5.2 · §6 · §11), ADR-0009의 `/images/` 예외, M1 계획의 백엔드 할 일, `CLAUDE.md` (Claude, 문서 커밋을 따로 둔다)
- [x] 2. `infra`: 로컬 Garage(`infra/dev/compose.yml` · `garage.toml`), `infra/storage/init.sh`(버킷 · 키 · 웹 공개), `infra/seed/images.sh`(시드 그림 올리기), `./dev up` · `./dev storage` (Claude)
- [x] 3. `deploy`: nginx `/images/` → 저장소의 웹 엔드포인트, 본문 3M, `deploy.sh`의 안내와 `deploy-test.sh`, `.env.example`, `README.md` (Claude)
- [x] 4. `contract` · `core` · `demo`: 경로 · 형식 · 크기 · 에러코드, 포트 `uploadProductImage`, 파일 규칙과 문구, 더미 구현 (Claude)
- [x] 5. `web`: 상품 등록 폼의 파일 고르기 · 올리기 · 미리보기, 더미가 올린 그림의 주소 풀기, 개발 서버의 `/images/uploads` 프록시 (Claude)
- [x] 6. 메인 배너 그림 세 장 (`client/web/src/jsMain/resources/images/banners/<name>.webp`), 저장본 `version` 5 (Claude)
- [ ] 7. 백엔드: `catalog`의 `POST /api/admin/products/images` ([M1 계획 "상품 이미지 올리기의 백엔드 할 일"](../M1-core-loop.md), 사용자)
- [ ] 8. `core`의 gateway 구현이 multipart로 올린다 (7 뒤, [M4-06](06-gateway.md)의 관리자 쓰기와 함께)
- [ ] 9. 운영: homeserver-infra에 `infra-garage`, 홈서버에서 `init.sh` · `images.sh` · nginx 다시 적용 ([infra/storage/README.md](../../../infra/storage/README.md) "처음 한 번", 사용자). 홈서버의 `infra-garage` · `init.sh` · `images.sh`와 콘솔 nginx의 `/images/`는 [M4-07](07-deploy.md) 단계 5에서 했다. 남은 것은 호스트 nginx의 본문 3M과 homeserver-infra 저장소의 사본이다 ([M4-07](07-deploy.md) 단계 6 · 7)

## 확인 기준

- `client/`에서 `./gradlew clean allTests :web:jsBrowserDistribution`이 통과한다.
- 개발 서버 + 헤드리스 Chrome으로 관리자가 그림을 올려 상품을 등록하는 한 바퀴가 데스크톱(1440px) · 390px에서 돌고 콘솔 오류가 없다.
- `./dev up`을 두 번 돌려도 같은 결과이고, 저장소의 웹 엔드포인트가 시드 그림을 로그인 없이 준다.
- `bash deploy/deploy-test.sh`가 통과한다.

## 규칙과 테스트

| 규칙 (F001 §2 · §5.2) | 코드 | 테스트 |
|---|---|---|
| 형식은 파일의 앞 바이트로 판정한다 (JPEG · PNG · WebP). 그 밖은 형식 없음 | `contract` `ImageFileType.of` | `contract` `ImageFileTest.typeIsReadFromLeadingSignature` · `otherFilesHaveNoType` |
| `Content-Type` · 확장자 | `ImageFileType` | `ImageFileTest.contentTypeAndExtensionFollowF001` |
| 크기 1바이트 ~ 2,097,152바이트 | `CommerceRules.isImageFileSize` | `ImageFileTest.sizeIsOneByteToTwoMebibytes` |
| 주소 `/images/uploads/<UUID>.<확장자>`, 경로 · 파트 이름 | `CommerceRules.uploadedImageUrl` · `AdminApiPaths` | `ImageFileTest.uploadedImageUrlIsImagesUploadsUuidDotExtension` |
| 판정 순서: 빈 파일(400) → 형식(422) → 크기(422) | `core` `ImageFileRules.problem` | `core` `ImageFileTest.emptyThenTypeThenSize` · `problemsMapToF001ErrorCodesAndReadableText` |
| 올리면 주소 · 형식 · 크기를 돌려준다. 같은 파일도 올릴 때마다 새 객체다 | `demo` `DemoCommerceApi.uploadProductImage` | `demo` `ImageUploadTest.uploadReturnsUploadsUrlWithSniffedTypeAndSize` · `sameFileTwiceMakesTwoObjects` |
| 받은 주소를 그대로 상품 등록에 넣는다 | `createProduct` | `ImageUploadTest.uploadedUrlGoesIntoProductAsIs` |
| 거절: 빈 파일 · 형식 · 크기 | `uploadProductImage` | `ImageUploadTest.rejectsEmptyWrongTypeAndTooLarge` |
| 관리자만 올린다 (401 · 403) | `admin()` | `ImageUploadTest.onlyAdminUploads` |
| gateway 구현은 아직 연결하지 않았다 | `GatewayCommerceApi.uploadProductImage` | `core` `GatewayTest.everythingButCatalogQueriesIsNotConnectedAndSendsNothing` |

## 기록

- **콘솔은 올리기 전에 같은 규칙으로 먼저 본다.** 파일의 크기는 읽기 전에, 형식은 읽은 바이트로 판정해 칸 아래에 오류를 놓고 서버를 부르지 않는다. 서버(더미)는 같은 규칙으로 다시 판정한다.
- **올리기와 등록은 두 번의 호출이다** (ADR-0013). 파일을 고르면 바로 올리고, 받은 주소가 "대표 이미지 주소" 칸에 들어간다. 주소 칸은 그대로 있어 밖의 주소를 직접 넣을 수도 있다. "그림 빼기"는 주소만 비우고 올린 객체는 남는다(지우는 API가 없다).
- **더미는 올린 그림을 브라우저에 둔다.** `localStorage`의 `commerce-demo-upload:<주소>`에 base64로 두고 목록은 `commerce-demo-uploads`다. 화면은 `Backend.imageSrc`가 그 주소를 object URL로 바꿔 보여 준다(상품 카드 · 상세 · 관리자 표 · 배너). `localStorage`의 한도(브라우저마다 5MiB쯤)를 넘으면 저장이 조용히 실패하고, 그 그림은 새로 고침 뒤 자리 그림으로 나온다. `Backend.resetDemo()`가 함께 지운다.
- **개발 서버는 `/images/uploads/**`만 로컬 Garage(19641)로 넘긴다.** `Host: commerce-images`를 붙이고 `/images`를 뗀다. `/images/products` · `/images/banners`는 번들의 파일이 그대로 나온다. 운영에서는 nginx가 `/images/` 전체를 저장소로 넘기므로 번들의 그림은 쓰이지 않는다. 주소는 env `COMMERCE_IMAGES_URL`로 바꾼다.
- **배너 그림 세 장은 생성 그림이다.** FLUX.2-klein-9B(비상업 라이선스)로 1280×448을 만들어 WebP(q82)로 줄였다(합쳐 약 67KiB). 글자가 얹히는 왼쪽은 비워 그렸고 제목은 HTML이 얹는다. 원본 PNG와 프롬프트는 저장소에 두지 않는다. 자리 SVG 셋은 지웠다.
- **저장본 `version`을 5로 올렸다.** 배너 주소가 `.svg`에서 `.webp`로 바뀌어 옛 저장본을 버린다.
- **운영에는 아무것도 적용하지 않았다.** `deploy/docker-compose.yml`과 `config-repo/catalog-service.yml`에는 저장소 env를 아직 넣지 않았다. 값이 없으면 부팅이 실패해야 하는 설정이라(CLAUDE.md "인프라") 단계 7의 커밋에서 어댑터와 함께 넣는다.
- 확인 (2026-12-08): `clean allTests :web:jsBrowserDistribution` 통과(테스트 369건). 헤드리스 Chrome 시나리오 — 올리기 11건, 메인 · 전시 33건 통과, 콘솔 오류 0건. `./dev up` 두 번(그림 94장), 저장소의 익명 GET 200 · 없는 키와 목록 404 · 웹 엔드포인트의 PUT 400 · 서명 없는 S3 요청 403. nginx `/images/` 블록을 컨테이너로 띄워 로컬 Garage에 대고 200 · 404 · 쓰기 거절을 확인. `deploy-test.sh` 158건 통과.

## 화면

| 화면 | 파일 |
|---|---|
| 그림을 올린 등록 폼 (1440px) | [admin-products-upload-desktop.png](10-product-image-upload/admin-products-upload-desktop.png) |
| 형식 · 크기 오류 (1440px) | [admin-products-upload-error-desktop.png](10-product-image-upload/admin-products-upload-error-desktop.png) |
| 올린 그림으로 등록한 상품의 행 (1440px) | [admin-products-uploaded-row-desktop.png](10-product-image-upload/admin-products-uploaded-row-desktop.png) |
| 등록 폼 (390px) | [admin-products-upload-mobile.png](10-product-image-upload/admin-products-upload-mobile.png) |

새 배너가 들어간 메인 화면은 [M4-08의 화면](08-main-display.md)에 다시 찍었다.
