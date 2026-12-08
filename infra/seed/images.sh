#!/usr/bin/env bash
# 가게의 처음 그림(시드 상품 그림 · 메인 배너)을 상품 이미지 저장소 Garage 의 버킷 commerce-images 에 올린다 (ADR-0013).
#   client/web/src/jsMain/resources/images/products/*.webp  →  products/<slug>.webp   (공개 주소 /images/products/<slug>.webp)
#   client/web/src/jsMain/resources/images/banners/*.webp   →  banners/<name>.webp    (공개 주소 /images/banners/<name>.webp)
# infra/seed/catalog.json 의 imageUrl 이 가리키는 주소가 이것으로 채워진다. 관리자가 올린 그림(uploads/)은 건드리지 않는다.
#
# 여러 번 해도 안전하다. 크기 · 시각이 같은 파일은 다시 올리지 않고, 저장소에만 있는 파일은 지우지 않는다.
# aws-cli 컨테이너가 S3 API 로 올린다 (infra/db/migrate.sh 가 Flyway 컨테이너를 쓰는 것과 같다). --network 로 Garage 가 있는 docker 망을 준다.
#
# 사용:
#   bash infra/seed/images.sh [--env-file F] --network N --endpoint URL [--dry-run]
#   env IMAGE_STORAGE_ACCESS_KEY · IMAGE_STORAGE_SECRET_KEY   infra/storage/init.sh 가 가져온 접근 키
#
#   로컬:    ./dev storage                (망 commerce-dev, http://garage:3900)
#   홈서버:  bash infra/seed/images.sh --env-file ~/deploy-src/commerce.env --network infra-net --endpoint http://infra-garage:3900
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SOURCE="$ROOT/client/web/src/jsMain/resources/images"
BUCKET="commerce-images"
REGION="garage"
AWS_CLI_IMAGE="${AWS_CLI_IMAGE:-amazon/aws-cli:2.43.4}"
FOLDERS=(products banners)
export MSYS_NO_PATHCONV=1

die() { echo "images: $*" >&2; exit 1; }

ENV_FILE=""
NETWORK=""
ENDPOINT=""
DRY_RUN=0
while [[ $# -gt 0 ]]; do
    case "$1" in
        --env-file) ENV_FILE="${2:?--env-file 에 파일이 필요하다}"; shift 2 ;;
        --network) NETWORK="${2:?--network 에 망 이름이 필요하다}"; shift 2 ;;
        --endpoint) ENDPOINT="${2:?--endpoint 에 주소가 필요하다}"; shift 2 ;;
        --dry-run) DRY_RUN=1; shift ;;
        -h|--help) sed -n '2,15p' "${BASH_SOURCE[0]}"; exit 0 ;;
        *) die "모르는 인자: $1" ;;
    esac
done
if [[ -n "$ENV_FILE" ]]; then
    [[ -r "$ENV_FILE" ]] || die "읽을 수 없다: $ENV_FILE"
    set -a
    # shellcheck disable=SC1090
    . <(tr -d '\r' <"$ENV_FILE")
    set +a
fi

[[ -n "$NETWORK" ]] || die "--network 가 필요하다 (Garage 가 있는 docker 망)"
[[ -n "$ENDPOINT" ]] || die "--endpoint 가 필요하다 (예: http://infra-garage:3900)"
[[ -n "${IMAGE_STORAGE_ACCESS_KEY:-}" ]] || die "IMAGE_STORAGE_ACCESS_KEY 가 필요하다"
[[ -n "${IMAGE_STORAGE_SECRET_KEY:-}" ]] || die "IMAGE_STORAGE_SECRET_KEY 가 필요하다"
command -v docker >/dev/null 2>&1 || die "docker 가 없다"
for folder in "${FOLDERS[@]}"; do
    [[ -d "$SOURCE/$folder" ]] || die "폴더가 없다: $SOURCE/$folder"
done

host_path() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }

aws() {
    docker run --rm --network "$NETWORK" \
        -e AWS_ACCESS_KEY_ID="$IMAGE_STORAGE_ACCESS_KEY" \
        -e AWS_SECRET_ACCESS_KEY="$IMAGE_STORAGE_SECRET_KEY" \
        -e AWS_DEFAULT_REGION="$REGION" \
        -v "$(host_path "$SOURCE"):/src:ro" \
        "$AWS_CLI_IMAGE" --endpoint-url "$ENDPOINT" "$@"
}

extra=()
if [[ "$DRY_RUN" -eq 1 ]]; then extra+=(--dryrun); fi

for folder in "${FOLDERS[@]}"; do
    local_count="$(find "$SOURCE/$folder" -maxdepth 1 -name '*.webp' | wc -l | tr -d ' ')"
    echo "== $folder ($local_count장) → s3://$BUCKET/$folder/"
    aws s3 sync "/src/$folder" "s3://$BUCKET/$folder" \
        --exclude '*' --include '*.webp' \
        --content-type image/webp --cache-control 'public, max-age=86400' \
        --no-progress "${extra[@]}"
    if [[ "$DRY_RUN" -eq 0 ]]; then
        remote_count="$(aws s3 ls "s3://$BUCKET/$folder/" | grep -c '\.webp$' || true)"
        echo "images: 저장소의 $folder/ 는 $remote_count장이다"
        [[ "$remote_count" -ge "$local_count" ]] || die "$folder 가 모자란다 (로컬 $local_count, 저장소 $remote_count)"
    fi
done
