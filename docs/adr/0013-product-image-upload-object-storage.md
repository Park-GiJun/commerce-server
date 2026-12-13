# ADR-0013. 상품 이미지는 catalog가 multipart로 받아 S3 호환 오브젝트 저장소(Garage)에 넣고, 공개 주소 `/images/**`로 내보낸다

- 상태: Accepted · 2026-12-08
- 관련: [F001 §2 · §3 · §4 · §5.2 · §6 · §11](../design/F001-core-commerce-loop.md), [ADR-0003](0003-order-saga-and-data-ownership.md), [ADR-0008](0008-kafka-topic-and-group-prefix.md), [ADR-0009](0009-homeserver-deploy-registry-images.md), [ADR-0011](0011-console-client-kmp-compose-html.md), [infra/storage/README.md](../../infra/storage/README.md)

## 맥락
- 상품의 대표 이미지는 주소(`ImageUrl`) 하나였고, 파일을 받거나 보관하지 않았다. 관리자는 이미 어딘가에 올라가 있는 그림의 주소를 손으로 넣어야 했다.
- 시드 상품의 그림(91장)과 메인 배너(3장)는 콘솔의 정적 자원이다. 콘솔 번들 안의 그림은 번들을 다시 빌드해야 바뀌므로 관리자가 올리는 그림을 둘 수 없고, `catalog.json`의 `imageUrl`(`/images/products/<slug>.webp`)과 올린 그림의 주소가 같은 경로(`/images/`) 아래에서 한 곳을 가리켜야 한다.
- 대표 이미지의 주소는 `catalog.product.published.v1`으로 `cart` · `order` · `display`의 사본과 주문 줄 · 배송 줄에 퍼지고, 주문 줄의 값은 그 뒤 바뀌지 않는다 (F001 §9-7). 주소의 꼴을 바꾸면 계약과 이미 나간 레코드가 함께 걸린다.
- 서비스는 컨테이너이고 여러 개로 늘 수 있다. 컨테이너의 디스크에 쓴 파일은 다른 인스턴스가 보지 못하고 이미지를 바꾸면 사라진다.
- MinIO 커뮤니티판은 2025년 10월에 컨테이너 이미지 배포를 멈췄고 저장소가 보관 처리됐다. 새로 들이는 저장소로 고를 수 없다.

## 결정
- **업로드는 `catalog`가 받는다.** `POST /api/admin/products/images`(`multipart/form-data`, 파트 `file` 하나)를 `ProductAdminCommandWebAdapter`가 받고, 저장한 뒤 201로 `imageUrl`을 돌려준다. 상품의 대표 이미지는 `catalog`가 소유하는 값이라(F001 §4) 경계가 그대로이고 서비스가 늘지 않는다. gateway는 `/api/admin/**`을 `SCOPE_ADMIN`으로 막으므로 올릴 수 있는 것은 관리자뿐이다 (ADR-0004).
- **상품 등록은 그대로다. 올리기와 등록은 두 걸음이다.** 콘솔이 파일을 올려 `imageUrl`을 받고, 그 값을 `POST /api/admin/products`의 `imageUrl`에 넣는다. `ImageUrl`의 규칙, `product.image_url`, `catalog.product.published.v1`의 페이로드, 사본 · 주문 줄은 바뀌지 않는다. 밖의 주소(`https://…`)를 직접 넣는 길도 남는다.
- **올린 파일의 기록을 DB에 두지 않는다.** 업로드는 저장소에 객체 하나를 넣을 뿐이고 `catalog`의 표 · 이벤트를 건드리지 않는다. 올리고 상품에 붙이지 않은 그림은 저장소에 남는다(고아 객체). 지우는 일은 하지 않는다 (F001 §11).
- **받는 파일은 JPEG · PNG · WebP, 2MiB(2,097,152바이트)까지다.** 형식은 파일 앞머리의 서명으로 판정하고 파트의 `Content-Type`과 파일 이름은 믿지 않는다. 크기 변환 · 다시 인코딩은 하지 않는다. 판정은 순수 함수다 (불변식 10). 어긋나면 422 `IMAGE_TYPE_NOT_SUPPORTED` · `IMAGE_TOO_LARGE`, 파트가 없거나 비었으면 400 `INVALID_REQUEST`, 저장소에 쓰지 못하면 503 `IMAGE_STORAGE_UNAVAILABLE`이다 (F001 §6).
- **객체의 키는 `uploads/<UUID>.<확장자>`이고 공개 주소는 `/images/<키>`다.** 확장자는 판정한 형식의 것이다(`jpg` · `png` · `webp`). 키에 올린 사람이 준 이름을 쓰지 않는다. 같은 파일을 두 번 올리면 객체가 둘이다 (멱등 키를 받지 않는다). 객체는 넣은 뒤 바뀌지 않으므로 주소가 가리키는 그림도 바뀌지 않는다.
- **저장소는 S3 호환 오브젝트 저장소 Garage다.** 버킷은 `commerce-images` 하나다(접두사 `commerce-`, ADR-0008과 같은 격리). 버킷 안의 자리는 셋이다: 관리자가 올린 그림 `uploads/`, 시드 상품 그림 `products/<slug>.webp`, 메인 배너 `banners/<이름>.webp`.
- **`catalog`는 S3 API로 쓴다.** 접근 키는 버킷에 읽기 · 쓰기만 가진 `commerce-catalog` 하나이고 env `IMAGE_STORAGE_ACCESS_KEY` · `IMAGE_STORAGE_SECRET_KEY`로 받는다(시크릿, fallback 없음). 주소는 env `IMAGE_STORAGE_ENDPOINT`다. 클라이언트는 AWS SDK for Java 2.x의 `S3AsyncClient`(경로 방식 주소, 리전 `garage`)이고 `suspend`로 감싼다. 저장소는 다른 서비스가 아니라 DB · Kafka 같은 인프라다. "다른 서비스의 상태는 메시지로 바꾼다"(규칙 1)와 부딪히지 않는다.
- **아웃바운드 포트의 접미사에 `Storage`를 더한다.** 오브젝트 저장소의 포트는 `application/port/outbound/storage/`에 `<이름>StoragePort`로 두고 어댑터는 `infrastructure/adapter/outbound/storage/`다. DB `Persistence` · Kafka `Message` · Redis `Cache` · HTTP `Client`에 이은 다섯 번째다. 다른 서비스를 부르는 `Client`와 섞지 않는다.
- **읽기는 서비스를 거치지 않는다.** 버킷에 웹 공개를 켜고, 공개 주소의 `/images/<키>`를 리버스 프록시가 Garage의 웹 엔드포인트로 넘긴다. 웹 엔드포인트는 서명 없는 GET · HEAD만 받고 목록을 내주지 않는다. S3 API는 서명 없는 요청을 거절한다.
  - 운영: 콘솔 컨테이너의 nginx가 `/images/`를 `infra-net`의 `infra-garage:3902`(Garage 웹 엔드포인트, `Host: commerce-images`)로 넘긴다 (`client/web/nginx.conf`, ADR-0009). GET · HEAD만 받고 없는 그림 · 목록 · 저장소 장애는 404다. 웹 엔드포인트는 호스트에 포트를 열지 않는다.
  - 로컬: 콘솔 개발 서버가 `/images/uploads`만 dev Garage(`127.0.0.1:19641`)로 넘긴다. 시드 그림 · 배너는 콘솔의 정적 자원이 그대로 낸다.
- **운영의 Garage는 홈서버 공용 인프라다.** Postgres · Kafka와 같이 `homeserver-infra` 저장소의 compose 프로젝트 `infra`에 `infra-garage`로 두고 `infra-net`에 붙인다. 이 저장소가 갖는 것은 commerce의 몫이다: 버킷 · 접근 키 · 웹 공개를 맞추는 `infra/storage/init.sh`(토픽을 만드는 `infra/kafka/create-topics.sh`와 같은 자리), 시드 그림을 올리는 `infra/seed/images.sh`, nginx의 `/images/`, `catalog`의 env, 로컬 dev의 Garage(`infra/dev/compose.yml`).
- **시드 그림은 저장소에 올린다.** `infra/seed/images.sh`가 콘솔의 정적 자원(`client/web/src/jsMain/resources/images/{products,banners}`)을 `products/` · `banners/`에 맞춘다. `catalog.json`의 `imageUrl`은 그대로다. 그림의 정본은 저장소(git)의 파일이고 버킷의 것은 사본이다.

## 대안
- **호스트 볼륨 + nginx 정적 서빙**: 새 인프라가 없고 가장 단순하다. 대신 `catalog` 컨테이너가 호스트의 폴더에 묶여 인스턴스를 늘리거나 다른 호스트로 옮기기 어렵고, 쓰는 권한 · 소유자를 컨테이너와 nginx 사이에서 맞춰야 한다. 저장소를 바꾸면 서비스 코드가 바뀐다.
- **presigned URL로 브라우저가 저장소에 바로 올린다**: 파일 바이트가 서비스를 지나지 않아 큰 파일에 좋다. 대신 저장소의 S3 API를 공개 주소에 열고 CORS를 맞춰야 하고, 형식 · 크기를 올린 뒤에야 확인할 수 있어 검증 단계(또는 저장소 정책)가 따로 필요하다. 2MiB의 그림 한 장에는 얻는 것이 없다.
- **이미지 전담 서비스(`media`)**: 배너 같은 다른 그림도 한 곳에서 받는다. 대신 서비스 · DB · 포트 · 배포가 늘고(ADR-0003 · ADR-0012의 경계), 상품의 대표 이미지를 두 서비스가 나눠 갖게 된다. 지금 올리는 그림은 상품의 것뿐이다.
- **업로드와 상품 등록을 한 요청으로(multipart로 상품 등록)**: 걸음이 하나다. 대신 상품 등록 API의 본문이 JSON에서 multipart로 바뀌고, 저장소에 쓴 뒤 DB 쓰기가 실패하는 경우를 한 요청 안에서 다뤄야 한다. 시드 스크립트 · 밖의 주소를 넣는 길도 함께 바뀐다.
- **올린 파일을 표(`product_image`)에 적는다**: 고아 객체를 찾아 지울 수 있고 상품 등록이 "내가 올린 그림인가"를 확인할 수 있다. 대신 표 · 마이그레이션 · 정리 작업이 생기고, 밖의 주소를 허용하는 한 확인이 반쪽이다. 고아 객체가 문제라는 측정이 없다.
- **`catalog`가 그림을 내준다(`GET`을 서비스가 저장소에서 읽어 넘긴다)**: 프록시 설정이 없다. 대신 상품 목록 한 화면이 그림 스무 장의 요청을 `catalog`에 보내고, 그림 트래픽이 상품 조회와 같은 인스턴스 · 같은 이벤트 루프를 쓴다.
- **gateway가 `/images/**`를 저장소로 라우팅한다**: nginx가 경로를 가르지 않는다. 대신 정적 파일 트래픽이 JWT 필터가 있는 gateway를 지나고, 저장소의 주소가 gateway 설정에 들어간다.
- **SeaweedFS · RustFS**: 둘 다 S3 호환이고 컨테이너 하나로 뜬다. Garage는 메모리를 10MiB쯤 쓰고(홈서버의 다른 컨테이너와 나눠 쓴다), 웹 엔드포인트가 "서명 없는 읽기만"을 S3 API와 다른 포트로 갈라 준다.
- **업로드 키를 `products/<UUID>`에 둔다**: 상품 그림이 한 자리에 모인다. 대신 시드 그림(`products/<slug>.webp`)과 섞여 로컬에서 "시드는 콘솔이, 올린 것은 저장소가" 내는 경로를 가를 수 없다.

## 결과
- F001 §2 · §11의 "파일을 올려 받거나 보관하지 않는다"가 바뀐다. 크기 변환, 상품당 여러 장, 올린 그림의 삭제 · 교체는 여전히 하지 않는다.
- `catalog`에 Kafka · PostgreSQL 말고 세 번째 바깥 의존(저장소)이 생긴다. 저장소가 죽으면 업로드만 503이고, 상품 등록 · 공개 · 조회는 저장소를 부르지 않아 그대로 돈다. 이미 올린 그림은 저장소가 살아 있는 한 nginx가 내준다.
- 업로드 요청의 본문(2MiB)이 gateway와 `catalog`를 지난다. nginx의 `client_max_body_size`를 1M에서 3M으로 올린다. gateway와 `catalog`의 multipart 한도도 같은 값에 맞추고, 파트를 메모리에 통째로 올리지 않는 쪽(`FilePart`)으로 받는다.
- 상품 등록은 여전히 `imageUrl`이 가리키는 곳을 확인하지 않는다. 없는 키를 넣으면 그림이 404이고 콘솔이 자리 표시를 놓는다.
- 운영의 공개 주소에서 경로 하나(`/images/`)가 gateway를 거치지 않는다. 운영에서 `/images/`는 저장소가 낸다. 콘솔 번들 안의 같은 그림은 로컬 개발 서버에서만 나온다.
- 버킷의 그림은 누구나 주소를 알면 읽는다. 올리는 것은 가게의 상품 그림뿐이고 비공개 파일은 이 버킷에 넣지 않는다.
- 저장소의 데이터는 홈서버의 볼륨 하나에 있고 복제가 없다. 시드 그림은 git에서 다시 올릴 수 있지만 관리자가 올린 그림(`uploads/`)은 볼륨이 정본이다. 백업은 홈서버 인프라의 일이다.
- 한 번 가져온 접근 키 ID는 Garage가 다시 받지 않는다. 시크릿을 바꾸려면 새 키 ID를 만들어 `init.sh`로 가져오고 env를 바꾼다.
- 로컬 `./dev up`이 Garage 컨테이너 하나를 더 띄우고 시드 그림을 올린다 (호스트 19640 S3 API · 19641 웹 엔드포인트).
- 콘솔: 관리자의 상품 등록 폼이 파일을 골라 올리고 받은 주소를 넣는다. 더미는 같은 규칙(형식 · 크기)으로 판정하고 그림을 브라우저(`localStorage`)에만 둔다. gateway 구현은 M4-06을 따른다 ([M4-10](../plan/M4/10-product-image-upload.md)).
