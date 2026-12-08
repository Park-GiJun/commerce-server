#!/usr/bin/env bash
# 상품 이미지 저장소 Garage 를 쓸 수 있게 맞춘다 (ADR-0013). 여러 번 해도 안전하다. 이미 된 단계는 건너뛴다.
#   1. 레이아웃: 노드 하나에 역할을 주고 적용한다 (적용 전에는 쓰기를 받지 않는다)
#   2. 버킷 commerce-images
#   3. 접근 키: env 의 IMAGE_STORAGE_ACCESS_KEY · IMAGE_STORAGE_SECRET_KEY 를 가져와 버킷에 읽기 · 쓰기를 준다
#   4. 웹 공개: 버킷의 객체를 웹 엔드포인트(3902)에서 서명 없이 GET 으로 읽게 한다. 목록 · 쓰기는 열리지 않는다
#
# Garage 컨테이너 안의 CLI 를 docker exec 로 부른다 (infra/kafka/create-topics.sh 와 같은 방식).
#
# 사용:
#   bash infra/storage/init.sh [--env-file F]
#   env GARAGE_CONTAINER   Garage 컨테이너 이름. 기본 infra-garage (홈서버 공용 인프라. 로컬 dev 는 commerce-dev-garage)
#   env GARAGE_CAPACITY    레이아웃에 적는 용량. 기본 10G (노드가 하나라 배치에는 쓰이지 않는다)
#
#   로컬:    ./dev storage
#   홈서버:  bash infra/storage/init.sh --env-file ~/deploy-src/commerce.env
#
# 키 형식: 접근 키 ID 는 GK + 16진수 24자, 시크릿은 16진수 64자다. 만들기: echo "GK$(openssl rand -hex 12)" ; openssl rand -hex 32
# 한 번 가져온 키 ID 는 지워도 다시 쓸 수 없다. 시크릿을 바꾸려면 새 키 ID 로 가져온다.
set -euo pipefail

BUCKET="commerce-images"
KEY_NAME="commerce-catalog"
CONTAINER="${GARAGE_CONTAINER:-infra-garage}"
CAPACITY="${GARAGE_CAPACITY:-10G}"
export MSYS_NO_PATHCONV=1

die() { echo "storage: $*" >&2; exit 1; }

ENV_FILE=""
while [[ $# -gt 0 ]]; do
    case "$1" in
        --env-file) ENV_FILE="${2:?--env-file 에 파일이 필요하다}"; shift 2 ;;
        -h|--help) sed -n '2,19p' "${BASH_SOURCE[0]}"; exit 0 ;;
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

ACCESS_KEY="${IMAGE_STORAGE_ACCESS_KEY:-}"
SECRET_KEY="${IMAGE_STORAGE_SECRET_KEY:-}"
[[ -n "$ACCESS_KEY" ]] || die "IMAGE_STORAGE_ACCESS_KEY 가 필요하다"
[[ -n "$SECRET_KEY" ]] || die "IMAGE_STORAGE_SECRET_KEY 가 필요하다"
[[ "$ACCESS_KEY" =~ ^GK[0-9a-f]{24}$ ]] || die "IMAGE_STORAGE_ACCESS_KEY 는 GK + 16진수 24자다"
[[ "$SECRET_KEY" =~ ^[0-9a-f]{64}$ ]] || die "IMAGE_STORAGE_SECRET_KEY 는 16진수 64자다"

command -v docker >/dev/null 2>&1 || die "docker 가 없다"
docker inspect "$CONTAINER" >/dev/null 2>&1 || die "컨테이너가 없다: $CONTAINER"

garage() { docker exec "$CONTAINER" /garage "$@"; }

quiet() {
    local out
    out="$("$@" 2>&1)" || { echo "$out" >&2; return 1; }
}

ready=0
for _ in $(seq 1 30); do
    if garage status >/dev/null 2>&1; then ready=1; break; fi
    sleep 1
done
[[ "$ready" -eq 1 ]] || die "Garage 가 응답하지 않는다: $CONTAINER"

if garage status 2>/dev/null | grep -q "NO ROLE ASSIGNED"; then
    node="$(garage node id -q 2>/dev/null | cut -d@ -f1)"
    [[ -n "$node" ]] || die "노드 ID 를 읽지 못했다"
    quiet garage layout assign -z dc1 -c "$CAPACITY" "$node"
    version="$(garage layout show 2>/dev/null | sed -n 's/.*apply --version \([0-9][0-9]*\).*/\1/p' | head -n 1)"
    quiet garage layout apply --version "${version:-1}"
    echo "storage: 레이아웃을 적용했다 (노드 ${node:0:16}, $CAPACITY)"
else
    echo "storage: 레이아웃은 이미 있다"
fi

if garage bucket info "$BUCKET" >/dev/null 2>&1; then
    echo "storage: 버킷은 이미 있다 ($BUCKET)"
else
    quiet garage bucket create "$BUCKET"
    echo "storage: 버킷을 만들었다 ($BUCKET)"
fi

if garage key info "$ACCESS_KEY" >/dev/null 2>&1; then
    echo "storage: 접근 키는 이미 있다 ($ACCESS_KEY)"
else
    quiet garage key import --yes -n "$KEY_NAME" "$ACCESS_KEY" "$SECRET_KEY"
    echo "storage: 접근 키를 가져왔다 ($ACCESS_KEY)"
fi

quiet garage bucket allow --read --write "$BUCKET" --key "$ACCESS_KEY"
quiet garage bucket website --allow "$BUCKET"
echo "storage: $BUCKET 에 키의 읽기 · 쓰기와 웹 공개를 맞췄다"
