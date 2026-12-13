#!/usr/bin/env bash
# commerce-server 홈서버 배포. Jenkinsfile 과 수동 배포가 같이 쓴다. 근거는 docs/adr/0009, 쓰는 법은 deploy/README.md.
#
#   bash deploy/deploy.sh [옵션] [대상]
#     대상      changed(기본) | all | 쉼표 목록 (예: order-service,api-gateway,console)
#     --env-file PATH    compose env 파일 (기본: env ENV_FILE)
#     --tag TAG          빌드하지 않고 이 태그(VERSION 값, 예: 0.1.3)를 pull 해 띄운다. 롤백용. 대상은 쉼표 목록 또는 all
#     --base COMMIT      changed 의 비교 기준 (기본: DEPLOYED_COMMIT 파일)
#     --files-from PATH  git diff 대신 이 파일의 경로 목록으로 대상을 고른다 (매핑 확인용, --dry-run 과 함께)
#     --dry-run          계획과 실행할 명령만 출력한다
#
#   env COMMERCE_BUILDER           이미지를 빌드할 buildx 빌더 이름. 비면 이 호스트의 기본 빌더로 빌드한다
#   env COMMERCE_BUILDER_ENDPOINT  그 이름의 빌더가 없을 때 만들 docker 엔드포인트 (예: ssh://<빌드 서버>)
#
# 빌드 배포: 토픽 → 레지스트리 확인(같은 태그를 덮어쓰지 않는다) → 이미지(하나씩, Gradle 은 첫 이미지에서 한 번) · push(VERSION · latest) → pull(VERSION) → up(플랫폼 먼저) → 설정만 바뀐 서비스 restart → DEPLOYED_COMMIT.
# 이미지는 docker buildx 로 빌드한다. jar 도 이미지 빌드 안에서 만든다 (루트 Dockerfile, ADR-0014). 빌더가 주어지면 빌드는 그 빌더(빌드 서버)에서 돌고 push 도 거기서 나간다.
# 태그는 HEAD 의 루트 VERSION 이다 (.githooks/pre-commit 이 커밋마다 올린다).
# 롤백(--tag): pull(그 태그) → up. 빌드 · 토픽 · DEPLOYED_COMMIT 은 건드리지 않는다.
# 대상이 아닌 모듈은 지금 떠 있는 컨테이너의 태그를 그대로 쓴다. 레지스트리 로그인(docker login git.gijun.net)은 부르는 쪽이 해 둔다.
# 빌드 컨텍스트는 git archive HEAD 를 임시 폴더에 푼 것이다. 커밋한 것만 들어가고, buildx 가 빌더로 보내므로 bind mount 가 없다.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$ROOT/deploy/docker-compose.yml"
STATE_FILE="${DEPLOYED_COMMIT_FILE:-$ROOT/DEPLOYED_COMMIT}"
REGISTRY_PREFIX="${REGISTRY_PREFIX:-git.gijun.net/gijunpark}"
GRADLE_WORKERS="${GRADLE_WORKERS:-2}"
BUILDER="${COMMERCE_BUILDER:-}"
BUILDER_ENDPOINT="${COMMERCE_BUILDER_ENDPOINT:-}"
CONFIG_REPO="platform/config-server/src/main/resources/config-repo/"

BACKEND=(config-server discovery-server api-gateway user-service catalog-service inventory-service cart-service order-service payment-service shipping-service display-service)
PLATFORM=(config-server discovery-server)
CONSOLE=console
MODULES=("${BACKEND[@]}" "$CONSOLE")
CONSOLE_BACKEND_DEFAULT="${CONSOLE_BACKEND_DEFAULT:-mixed}"
CONFIG_CLIENTS=(api-gateway user-service catalog-service inventory-service cart-service order-service payment-service shipping-service display-service)

VERSION_RE='^[0-9]+\.[0-9]+\.[0-9]+$'

die() { echo "deploy: $*" >&2; exit 1; }

usage() { sed -n '4,13p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; }

ENV_FILE="${ENV_FILE:-}"
BASE=""
FILES_FROM=""
DRY_RUN=0
TARGET_SPEC=""
ROLLBACK_TAG=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --env-file) ENV_FILE="${2:?--env-file 값이 없다}"; shift 2 ;;
        --tag) ROLLBACK_TAG="${2:?--tag 값이 없다}"; shift 2 ;;
        --base) BASE="${2:?--base 값이 없다}"; shift 2 ;;
        --files-from) FILES_FROM="${2:?--files-from 값이 없다}"; shift 2 ;;
        --dry-run) DRY_RUN=1; shift ;;
        -h|--help) usage; exit 0 ;;
        -*) die "모르는 옵션: $1" ;;
        *) TARGET_SPEC="$1"; shift ;;
    esac
done
TARGET_SPEC="${TARGET_SPEC// /}"

if [[ -n "$ROLLBACK_TAG" ]]; then
    [[ "$ROLLBACK_TAG" =~ $VERSION_RE || "$ROLLBACK_TAG" =~ ^[0-9a-f]{7,40}$ ]] || die "--tag 는 VERSION 값(x.y.z)이다. VERSION 전에 올린 이미지는 커밋 해시(7~40자 소문자 16진수)로 준다: $ROLLBACK_TAG. latest 로는 배포하지 않는다."
    [[ -n "$TARGET_SPEC" && "$TARGET_SPEC" != "changed" ]] || die "--tag 에는 대상을 쉼표 목록이나 all 로 준다 (changed 는 쓸 수 없다)."
fi
[[ -n "$TARGET_SPEC" ]] || TARGET_SPEC="changed"

declare -A BUILD=()
declare -A PULL=()
declare -A RESTART=()
TOPICS=0
COMPOSE_CHANGED=0
UP_ALL=0
UNMAPPED=()
NOTICES=()
declare -A NOTICED=()

is_backend() {
    local s
    for s in "${BACKEND[@]}"; do if [[ "$s" == "$1" ]]; then return 0; fi; done
    return 1
}

is_module() { is_backend "$1" || [[ "$1" == "$CONSOLE" ]]; }

build_all_backend() {
    local s
    for s in "${BACKEND[@]}"; do BUILD[$s]=1; done
}

classify() {
    local f="$1" name
    case "$f" in
        docs/*|*.md) ;;
        client/web/src/jsMain/resources/images/*) BUILD[$CONSOLE]=1 ;;&
        client/*)
            BUILD[$CONSOLE]=1
            if [[ "$f" != client/web/src/jsMain/resources/images/* ]]; then return; fi
            ;;&
        "$CONFIG_REPO"*.yml)
            BUILD[config-server]=1
            name="${f#"$CONFIG_REPO"}"
            name="${name%.yml}"
            if [[ "$name" == "application" ]]; then
                for name in "${CONFIG_CLIENTS[@]}"; do RESTART[$name]=1; done
            elif is_backend "$name"; then
                RESTART[$name]=1
            else
                UNMAPPED+=("$f")
            fi
            ;;
        services/*/*|platform/*/*)
            name="${f#*/}"
            name="${name%%/*}"
            if is_backend "$name"; then BUILD[$name]=1; else UNMAPPED+=("$f"); fi
            ;;
        libs/*|build-logic/*|gradle/*|gradle.properties|gradlew|gradlew.bat|Dockerfile|.dockerignore) build_all_backend ;;
        *.gradle.kts)
            if [[ "$f" != */* ]]; then build_all_backend; else UNMAPPED+=("$f"); fi
            ;;
        infra/kafka/*) TOPICS=1 ;;
        infra/db/*|infra/init-databases.sql) NOTICES+=("DB 스키마가 바뀌었다 ($f). 배포는 적용하지 않는다: bash infra/db/migrate.sh --env-file <env 파일> --network infra-net migrate (infra/db/README.md).") ;;
        infra/storage/*) NOTICES+=("이미지 저장소 준비 스크립트가 바뀌었다 ($f). 배포는 적용하지 않는다: bash infra/storage/init.sh --env-file <env 파일> (infra/storage/README.md).") ;;
        infra/seed/images.sh|client/web/src/jsMain/resources/images/*)
            if [[ -z "${NOTICED[images]:-}" ]]; then
                NOTICED[images]=1
                NOTICES+=("시드 그림이 바뀌었다 ($f 등). 배포는 올리지 않는다: bash infra/seed/images.sh --env-file <env 파일> --network infra-net --endpoint http://infra-garage:3900 (infra/storage/README.md).")
            fi
            ;;
        deploy/docker-compose.yml) COMPOSE_CHANGED=1 ;;
        VERSION|.githooks/*|deploy/*|dev|infra/seed/*|.env.dev.example|infra/dev/*|Jenkinsfile|.gitignore|.gitattributes|.editorconfig|.claude/*|.github/*) ;;
        *) UNMAPPED+=("$f") ;;
    esac
}

select_all() {
    build_all_backend
    BUILD[$CONSOLE]=1
    TOPICS=1
    UP_ALL=1
}

HAS_GIT=0
if git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then HAS_GIT=1; fi
HEAD_SHA=""
if [[ "$HAS_GIT" -eq 1 ]]; then HEAD_SHA="$(git -C "$ROOT" rev-parse HEAD)"; fi

RECORD_STATE=0
if [[ -n "$ROLLBACK_TAG" ]]; then
    if [[ "$TARGET_SPEC" == "all" ]]; then
        for s in "${BACKEND[@]}"; do PULL[$s]=1; done
        UP_ALL=1
    else
        IFS=',' read -r -a picked <<<"$TARGET_SPEC"
        for s in "${picked[@]}"; do
            is_module "$s" || die "모르는 대상: $s (all · ${MODULES[*]})"
            PULL[$s]=1
        done
    fi
else
    case "$TARGET_SPEC" in
        changed)
            RECORD_STATE=1
            if [[ -n "$FILES_FROM" ]]; then
                [[ -r "$FILES_FROM" ]] || die "읽을 수 없다: $FILES_FROM"
                RECORD_STATE=0
                CHANGED_FILES="$(tr -d '\r' <"$FILES_FROM")"
            else
                [[ "$HAS_GIT" -eq 1 ]] || die "changed 는 git checkout 에서만 쓸 수 있다. 대상을 직접 고르거나 git clone 으로 받는다 (deploy/README.md)."
                if [[ -z "$BASE" && -s "$STATE_FILE" ]]; then BASE="$(tr -d '[:space:]' <"$STATE_FILE")"; fi
                if [[ -z "$BASE" ]]; then
                    echo "기준 커밋이 없다 ($STATE_FILE). 전부 배포한다."
                    CHANGED_FILES=""
                    select_all
                elif ! git -C "$ROOT" cat-file -e "$BASE^{commit}" 2>/dev/null; then
                    die "기준 커밋 $BASE 를 이 checkout 에서 찾지 못했다. git fetch 하거나 all 로 배포한다."
                else
                    CHANGED_FILES="$(git -C "$ROOT" diff --name-only "$BASE" HEAD)"
                    echo "바뀐 파일 ($BASE..${HEAD_SHA:0:7}):"
                    if [[ -n "$CHANGED_FILES" ]]; then printf '  %s\n' $CHANGED_FILES; else echo "  (없음)"; fi
                fi
            fi
            while IFS= read -r f; do
                if [[ -n "$f" ]]; then classify "$f"; fi
            done <<<"$CHANGED_FILES"
            ;;
        all)
            RECORD_STATE=1
            select_all
            ;;
        *)
            IFS=',' read -r -a picked <<<"$TARGET_SPEC"
            for s in "${picked[@]}"; do
                if is_module "$s"; then
                    BUILD[$s]=1
                elif [[ "$s" == "topics" ]]; then
                    TOPICS=1
                else
                    die "모르는 대상: $s (changed · all · ${MODULES[*]} · topics)"
                fi
            done
            ;;
    esac
    for s in "${!BUILD[@]}"; do PULL[$s]=1; done
fi

BUILD_LIST=()
PULL_LIST=()
RESTART_LIST=()
for s in "${MODULES[@]}"; do
    if [[ -n "${BUILD[$s]:-}" ]]; then BUILD_LIST+=("$s"); fi
    if [[ -n "${PULL[$s]:-}" ]]; then PULL_LIST+=("$s"); fi
    if [[ -n "${RESTART[$s]:-}" && -z "${PULL[$s]:-}" ]]; then RESTART_LIST+=("$s"); fi
done

NEW_TAG=""
if [[ -n "$ROLLBACK_TAG" ]]; then
    NEW_TAG="$ROLLBACK_TAG"
elif [[ ${#BUILD_LIST[@]} -gt 0 ]]; then
    [[ "$HAS_GIT" -eq 1 ]] || die "git checkout 이 아니다. 배포는 git archive 로 HEAD 를 빌드한다 (deploy/README.md)."
    NEW_TAG="$(git -C "$ROOT" show HEAD:VERSION 2>/dev/null | tr -d '[:space:]' || true)"
    [[ "$NEW_TAG" =~ $VERSION_RE ]] || die "HEAD 의 루트 VERSION 이 없거나 x.y.z 가 아니다: '$NEW_TAG'"
fi

yn() { if [[ "$1" -eq 1 ]]; then echo yes; else echo no; fi; }
echo "plan.build=${BUILD_LIST[*]}"
echo "plan.pull=${PULL_LIST[*]}"
echo "plan.tag=$NEW_TAG"
echo "plan.builder=$(if [[ ${#BUILD_LIST[@]} -gt 0 ]]; then echo "${BUILDER:-default}"; fi)"
echo "plan.restart=${RESTART_LIST[*]}"
echo "plan.topics=$(yn "$TOPICS")"
echo "plan.compose=$(yn "$COMPOSE_CHANGED")"
for f in "${UNMAPPED[@]}"; do echo "경고: 배포 대상을 정하지 못한 파일이다. 필요하면 대상을 직접 골라 다시 배포한다: $f" >&2; done
for n in "${NOTICES[@]}"; do echo "알림: $n"; done

run() {
    if [[ "$DRY_RUN" -eq 1 ]]; then echo "+ $*"; else "$@"; fi
}

NOTHING=1
if [[ ${#PULL_LIST[@]} -gt 0 || ${#RESTART_LIST[@]} -gt 0 || "$TOPICS" -eq 1 || "$COMPOSE_CHANGED" -eq 1 ]]; then NOTHING=0; fi

if [[ "$NOTHING" -eq 0 ]]; then
    if [[ "$DRY_RUN" -eq 0 ]]; then
        [[ -n "$ENV_FILE" && -r "$ENV_FILE" ]] || die "--env-file 이 없거나 읽을 수 없다."
    else
        ENV_FILE="${ENV_FILE:-<env-file>}"
    fi
    if [[ ${#BUILD_LIST[@]} -gt 0 && -n "$(git -C "$ROOT" status --porcelain --untracked-files=no)" ]]; then
        echo "경고: 커밋하지 않은 변경은 배포에 들어가지 않는다. HEAD ${HEAD_SHA:0:7} (VERSION $NEW_TAG) 를 빌드한다." >&2
    fi
fi

module_dir() {
    case "$1" in
        config-server|discovery-server|api-gateway) echo "platform/$1" ;;
        *) echo "services/$1" ;;
    esac
}

image_of() { echo "$REGISTRY_PREFIX/commerce-$1"; }

tag_var() { local v="${1^^}"; echo "TAG_${v//-/_}"; }

running_tag() {
    local image
    image="$(docker inspect -f '{{.Config.Image}}' "commerce-$1" 2>/dev/null || true)"
    if [[ "$image" == "$(image_of "$1"):"* ]]; then echo "${image##*:}"; fi
}

declare -A TAGS=()
resolve_tags() {
    local s t
    for s in "${MODULES[@]}"; do
        if [[ -n "${PULL[$s]:-}" ]]; then
            t="$NEW_TAG"
        elif [[ "$DRY_RUN" -eq 1 ]]; then
            t="<running>"
        else
            t="$(running_tag "$s")"
        fi
        TAGS[$s]="${t:-none}"
    done
}

IMAGES_ENV=""
SRC_DIR=""
cleanup() {
    if [[ -n "$IMAGES_ENV" ]]; then rm -f "$IMAGES_ENV"; fi
    if [[ -n "$SRC_DIR" ]]; then rm -rf "$SRC_DIR"; fi
}
trap cleanup EXIT

write_images_env() {
    local s
    IMAGES_ENV="$(mktemp)"
    {
        echo "IMAGE_PREFIX=$REGISTRY_PREFIX"
        for s in "${MODULES[@]}"; do echo "$(tag_var "$s")=${TAGS[$s]}"; done
    } >"$IMAGES_ENV"
}

compose() {
    if [[ "$DRY_RUN" -eq 1 ]]; then
        echo "+ docker compose -f $COMPOSE_FILE --env-file $ENV_FILE --env-file <images.env> $*"
    else
        docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" --env-file "$IMAGES_ENV" "$@"
    fi
}

registry_has() {
    local out
    if out="$(docker manifest inspect "$1" 2>&1 >/dev/null)"; then return 0; fi
    if grep -qiE 'no such manifest|manifest unknown|not found' <<<"$out"; then return 1; fi
    die "레지스트리에서 $1 를 확인하지 못했다: $out"
}

skip_pushed() {
    local s ref rev keep=()
    echo "== 레지스트리 확인: $(image_of '<module>'):$NEW_TAG"
    for s in "${BUILD_LIST[@]}"; do
        ref="$(image_of "$s"):$NEW_TAG"
        if [[ "$DRY_RUN" -eq 1 ]]; then
            echo "+ docker manifest inspect $ref"
            keep+=("$s")
            continue
        fi
        if ! registry_has "$ref"; then
            keep+=("$s")
            continue
        fi
        docker pull -q "$ref" >/dev/null
        rev="$(docker inspect -f '{{index .Config.Labels "org.opencontainers.image.revision"}}' "$ref")"
        [[ "$rev" == "$HEAD_SHA" ]] || die "$ref 가 이미 레지스트리에 있다 (커밋 ${rev:0:7}). 덮어쓰지 않는다. VERSION 을 올린 커밋으로 다시 배포한다."
        echo "알림: $ref 는 이 커밋(${HEAD_SHA:0:7})으로 이미 push 됐다. 다시 빌드하지 않는다."
    done
    BUILD_LIST=("${keep[@]}")
}

ensure_builder() {
    if [[ "$DRY_RUN" -eq 1 ]]; then
        if [[ -n "$BUILDER" ]]; then echo "+ docker buildx inspect --bootstrap $BUILDER"; fi
        return
    fi
    docker buildx version >/dev/null 2>&1 || die "docker buildx 가 없다. 이미지는 BuildKit 으로만 빌드한다 (ADR-0014)."
    if [[ -z "$BUILDER" ]]; then
        echo "== 빌더: 이 호스트의 기본 빌더 (COMMERCE_BUILDER 가 비어 있다)"
        return
    fi
    echo "== 빌더: $BUILDER"
    if ! docker buildx inspect "$BUILDER" >/dev/null 2>&1; then
        [[ -n "$BUILDER_ENDPOINT" ]] || die "빌더 '$BUILDER' 가 없다. 만들어 두거나 COMMERCE_BUILDER_ENDPOINT 를 준다. 이 호스트에서 빌드하려면 COMMERCE_BUILDER 를 비운다."
        docker buildx create --name "$BUILDER" --driver docker-container "$BUILDER_ENDPOINT" >/dev/null
    fi
    docker buildx inspect --bootstrap "$BUILDER" >/dev/null \
        || die "빌더 '$BUILDER' 에 닿지 못했다. 빌드 서버가 켜져 있는지 본다. 이 호스트에서 빌드하려면 COMMERCE_BUILDER 를 비우고 다시 배포한다."
}

export_source() {
    if [[ "$DRY_RUN" -eq 1 ]]; then
        SRC_DIR="<src>"
        echo "+ git archive HEAD | tar -x -C <src>"
        return
    fi
    SRC_DIR="$(mktemp -d)"
    git -C "$ROOT" archive HEAD | tar -x -C "$SRC_DIR"
}

buildx_push() {
    local cmd=(docker buildx build)
    if [[ -n "$BUILDER" ]]; then cmd+=(--builder "$BUILDER"); fi
    cmd+=(--provenance=false --push "$@")
    if [[ "$DRY_RUN" -eq 1 ]]; then echo "+ ${STDIN_NOTE:-}${cmd[*]}"; else "${cmd[@]}"; fi
}

build_and_push() {
    local s image tasks=() labels args
    labels=(--label "org.opencontainers.image.revision=$HEAD_SHA" --label "org.opencontainers.image.version=$NEW_TAG")
    for s in "${BUILD_LIST[@]}"; do
        if is_backend "$s"; then tasks+=(":$(module_dir "$s" | tr '/' ':'):bootJar"); fi
    done
    if [[ ${#tasks[@]} -gt 0 ]]; then export_source; fi
    echo "== 이미지 빌드 · push (하나씩): $(image_of '<module>'):$NEW_TAG · latest"
    for s in "${BUILD_LIST[@]}"; do
        image="$(image_of "$s")"
        if [[ "$s" == "$CONSOLE" ]]; then
            args=(--build-arg "BACKEND_DEFAULT=$CONSOLE_BACKEND_DEFAULT" --build-arg "APP_VERSION=$NEW_TAG" "${labels[@]}" -t "$image:$NEW_TAG" -t "$image:latest" -)
            if [[ "$DRY_RUN" -eq 1 ]]; then
                STDIN_NOTE="git archive HEAD:client | " buildx_push "${args[@]}"
            else
                git -C "$ROOT" archive HEAD:client | buildx_push "${args[@]}"
            fi
            continue
        fi
        buildx_push --build-arg "APP=$s" --build-arg "GRADLE_TASKS=${tasks[*]}" --build-arg "GRADLE_WORKERS=$GRADLE_WORKERS" \
            "${labels[@]}" -t "$image:$NEW_TAG" -t "$image:latest" -f "$SRC_DIR/Dockerfile" "$SRC_DIR"
    done
}

in_pull() { [[ -n "${PULL[$1]:-}" ]]; }

if [[ "$NOTHING" -eq 1 ]]; then
    echo "배포할 것이 없다."
else
    if [[ "$TOPICS" -eq 1 ]]; then
        echo "== Kafka 토픽"
        run bash "$ROOT/infra/kafka/create-topics.sh"
    fi

    if [[ ${#BUILD_LIST[@]} -gt 0 ]]; then skip_pushed; fi
    if [[ ${#BUILD_LIST[@]} -gt 0 ]]; then
        ensure_builder
        build_and_push
    fi

    resolve_tags
    missing=()
    for s in "${MODULES[@]}"; do
        echo "deploy.tags $s=${TAGS[$s]}"
        if [[ "${TAGS[$s]}" == "none" ]]; then missing+=("$s"); fi
    done
    if [[ "$DRY_RUN" -eq 0 ]]; then write_images_env; fi

    for s in "${PLATFORM[@]}"; do
        if [[ " ${missing[*]} " == *" $s "* && ( ${#RESTART_LIST[@]} -gt 0 || ${#PULL_LIST[@]} -gt 0 || "$COMPOSE_CHANGED" -eq 1 ) ]]; then
            die "$s 가 떠 있지 않다. 처음 배포는 all 로 한다."
        fi
    done

    if [[ ${#PULL_LIST[@]} -gt 0 ]]; then
        echo "== pull: ${PULL_LIST[*]}"
        compose pull "${PULL_LIST[@]}"
    fi

    echo "== 기동"
    platform_up=()
    for s in "${PLATFORM[@]}"; do
        if in_pull "$s" || [[ "$UP_ALL" -eq 1 || "$COMPOSE_CHANGED" -eq 1 || ${#RESTART_LIST[@]} -gt 0 ]]; then platform_up+=("$s"); fi
    done
    if [[ ${#platform_up[@]} -gt 0 ]]; then compose up -d --wait "${platform_up[@]}"; fi

    rest=()
    for s in "${MODULES[@]}"; do
        if [[ " ${PLATFORM[*]} " == *" $s "* ]]; then continue; fi
        if in_pull "$s"; then
            rest+=("$s")
        elif [[ "$COMPOSE_CHANGED" -eq 1 ]]; then
            if [[ " ${missing[*]} " == *" $s "* ]]; then
                echo "알림: $s 는 떠 있지 않아 건너뛴다. 띄우려면 대상으로 골라 배포한다."
            else
                rest+=("$s")
            fi
        fi
    done
    if [[ ${#rest[@]} -gt 0 ]]; then compose up -d --no-deps "${rest[@]}"; fi

    if [[ ${#RESTART_LIST[@]} -gt 0 ]]; then
        echo "== 설정만 바뀐 서비스 재기동"
        compose restart "${RESTART_LIST[@]}"
    fi
fi

if [[ "$RECORD_STATE" -eq 1 && -n "$HEAD_SHA" ]]; then
    if [[ "$DRY_RUN" -eq 1 ]]; then
        echo "+ echo $HEAD_SHA > $STATE_FILE"
    else
        echo "$HEAD_SHA" >"$STATE_FILE"
        echo "DEPLOYED_COMMIT = $HEAD_SHA"
    fi
fi
