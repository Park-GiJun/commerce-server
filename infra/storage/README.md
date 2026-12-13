# 상품 이미지 저장소

상품 이미지는 S3 호환 오브젝트 저장소 Garage의 버킷 `commerce-images`에 둔다. 왜 이렇게 하는지는 [ADR-0013](../../docs/adr/0013-product-image-upload-object-storage.md).

| 무엇 | 값 |
|---|---|
| 버킷 | `commerce-images` (웹 공개: 서명 없는 GET · HEAD만, 목록 없음) |
| 키 | `uploads/<UUID>.<jpg·png·webp>` 관리자가 올린 그림 · `products/<slug>.webp` 시드 상품 그림 · `banners/<이름>.webp` 메인 배너 |
| 공개 주소 | `/images/<키>` (예: `/images/products/kadenz-tkl-linear.webp`) |
| 접근 키 | `commerce-catalog` 하나. 버킷에 읽기 · 쓰기. env `IMAGE_STORAGE_ACCESS_KEY`(GK + 16진수 24자) · `IMAGE_STORAGE_SECRET_KEY`(16진수 64자) |
| S3 API | 포트 3900, 리전 `garage`, 경로 방식 주소. 서명한 요청만 받는다 |
| 웹 엔드포인트 | 포트 3902. 버킷은 `Host` 헤더로 고른다 (`Host: commerce-images`) |

| 파일 | 하는 일 |
|---|---|
| `infra/storage/init.sh` | 레이아웃 · 버킷 · 접근 키 · 웹 공개를 맞춘다. Garage 컨테이너 안의 CLI를 `docker exec`로 부른다. 여러 번 해도 안전하다 |
| `infra/seed/images.sh` | 시드 그림(상품 · 배너)을 `products/` · `banners/`에 올린다. aws-cli 컨테이너가 S3 API로 올린다. 같은 파일은 다시 올리지 않는다 |
| `infra/dev/garage.toml` | 로컬 dev Garage의 설정 |

## 로컬

`./dev up`이 Garage(`commerce-dev-garage`)를 띄우고 `init.sh` · `images.sh`까지 돌린다. 저장소만 다시 맞추려면 `./dev storage`. `.env.dev`에 저장소 값이 없으면 `.env.dev.example`의 로컬 전용 값으로 채운다.

| 무엇 | 주소 |
|---|---|
| S3 API | `http://localhost:19640` (`IMAGE_STORAGE_ENDPOINT`) |
| 웹 엔드포인트 | `http://127.0.0.1:19641` + `Host: commerce-images` |

```
curl -H 'Host: commerce-images' http://127.0.0.1:19641/products/kadenz-tkl-linear.webp -o /dev/null -w '%{http_code}\n'
```

콘솔 개발 서버(19630)는 `/images/uploads`만 이 웹 엔드포인트로 넘긴다. 시드 그림 · 배너는 콘솔의 정적 자원이 낸다.

## 홈서버

Garage는 홈서버 공용 인프라다. 컨테이너와 설정은 **`homeserver-infra` 저장소**(compose 프로젝트 `infra`)가 갖고, 이 저장소는 그 위에 commerce의 버킷 · 키 · 그림을 맞춘다.

### homeserver-infra에 넣을 것

`infra/docker-compose.yml`의 서비스 하나와 볼륨 둘, 설정 파일 하나다. 값은 로컬 dev(`infra/dev/compose.yml` · `infra/dev/garage.toml`)에서 확인한 것과 같다.

```yaml
  garage:
    image: dxflrs/garage:v2.6.0
    container_name: infra-garage
    restart: unless-stopped
    mem_limit: 256m
    environment:
      GARAGE_RPC_SECRET: ${GARAGE_RPC_SECRET:?}
    volumes:
      - ./garage/garage.toml:/etc/garage.toml:ro
      - garage_meta:/var/lib/garage/meta
      - garage_data:/var/lib/garage/data
    networks: [infra-net]
```

- `garage.toml`은 `infra/dev/garage.toml`과 같은 내용이다 (노드 하나, `replication_factor = 1`, S3 API 3900, 웹 엔드포인트 3902, `root_domain = ".web.garage"`).
- `GARAGE_RPC_SECRET`은 16진수 64자다 (`openssl rand -hex 32`). 서버의 `~/infra/.env`에만 둔다.
- 호스트에 포트를 열지 않는다. 웹 엔드포인트(3902)는 commerce의 콘솔 컨테이너가, S3 API(3900)는 `catalog`와 `images.sh`가 `infra-net` 안에서 쓴다.
- 볼륨 `garage_data`가 관리자가 올린 그림의 정본이다. 백업 대상에 넣는다.

### 이 저장소에서 하는 것 (처음 한 번)

1. env 파일(`~/deploy-src/commerce.env`)에 접근 키를 만들어 넣는다.
   ```
   echo "IMAGE_STORAGE_ACCESS_KEY=GK$(openssl rand -hex 12)"
   echo "IMAGE_STORAGE_SECRET_KEY=$(openssl rand -hex 32)"
   ```
2. 버킷 · 키 · 웹 공개: `bash infra/storage/init.sh --env-file ~/deploy-src/commerce.env` (컨테이너 `infra-garage`).
3. 시드 그림: `bash infra/seed/images.sh --env-file ~/deploy-src/commerce.env --network infra-net --endpoint http://infra-garage:3900`.
4. 콘솔 컨테이너(`commerce-console`)가 떠 있어야 한다. `/images/`를 저장소로 넘기는 것은 콘솔의 nginx다 (`bash deploy/deploy.sh --env-file ~/deploy-src/commerce.env console`). 올리기 API가 생기면 호스트 nginx의 `client_max_body_size 3M`도 적용한다 ([deploy/README.md](../../deploy/README.md)의 "처음 한 번" 6번).
5. 확인: `curl -s -o /dev/null -w '%{http_code}\n' https://sub.gijun.net/images/products/kadenz-tkl-linear.webp` → 200.

그림이나 스크립트가 바뀌면 배포(`deploy/deploy.sh`)가 알림만 남긴다. 2 · 3을 다시 돌린다.

### `catalog-service`가 쓸 때 (업로드 API)

업로드 API를 넣는 커밋에서 `deploy/docker-compose.yml`의 `catalog-service`에 env 셋을 더한다. 그 전에 더하면 env 파일에 값이 없는 배포가 멈춘다.

```yaml
      IMAGE_STORAGE_ENDPOINT: http://infra-garage:3900
      IMAGE_STORAGE_ACCESS_KEY: ${IMAGE_STORAGE_ACCESS_KEY:?IMAGE_STORAGE_ACCESS_KEY 가 필요하다}
      IMAGE_STORAGE_SECRET_KEY: ${IMAGE_STORAGE_SECRET_KEY:?IMAGE_STORAGE_SECRET_KEY 가 필요하다}
```

## 확인한 것

아래는 로컬 dev(Garage v2.6.0, Docker Desktop)에서 본 것이다. 홈서버에도 적용돼 있다: 공용 인프라의 `infra-garage`에 버킷 · 키 · 웹 공개를 맞추고 시드 그림을 올렸고, 공개 주소의 `/images/**`가 저장소의 그림을 준다 ([M4-07](../../docs/plan/M4/07-deploy.md) 기록). `catalog-service`의 올리기 API는 아직 없어 저장소에 쓰는 것은 `images.sh`뿐이다.

- `./dev up`: Garage가 뜨고 `init.sh`가 레이아웃 · 버킷 · 키 · 웹 공개를 맞추고 `images.sh`가 시드 그림(상품 · 배너)을 올린다. 두 번째 실행은 "이미 있다"만 적고 아무것도 다시 올리지 않는다.
- 웹 엔드포인트: 있는 그림 200(`image/webp`, `Cache-Control: public, max-age=86400`), 없는 그림 404, 버킷 루트(목록) 404, PUT 400. S3 API에 서명 없는 GET은 403.
- 콘솔 이미지(`client/Dockerfile`)를 띄워 dev Garage에 붙였다: `/images/products/<slug>.webp` · `/images/banners/<이름>.webp` 200, 없는 그림 · `/images/` · PUT · POST 404, 그 밖의 경로는 gateway 쪽으로 간다.
- 틀린 형식의 접근 키는 `init.sh`가 Garage를 부르기 전에 멈춘다.
- Garage 컨테이너의 메모리는 그림 94장(옛 가게의 시드)을 넣은 상태에서 10MiB쯤이었다.
