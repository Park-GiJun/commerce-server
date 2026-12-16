#!/usr/bin/env bash
# commerce-server 홈서버 배포. Jenkinsfile 과 수동 배포가 같이 쓴다. 근거는 docs/adr/0009 · 0017, 쓰는 법은 deploy/README.md.
#
#   bash deploy/deploy.sh [옵션] [대상]
#     대상      changed(기본) | all | 쉼표 목록 (예: order-service,api-gateway,console)
#     --env-file PATH    compose env 파일 (기본: env ENV_FILE)
#     --base COMMIT      changed 의 비교 기준 (기본: DEPLOYED_COMMIT 파일)
#     --files-from PATH  git diff 대신 이 파일의 경로 목록으로 대상을 고른다 (매핑 확인용, --dry-run 과 함께)
#     --dry-run          계획과 실행할 명령만 출력한다
#
# 순서: 토픽 → 이미지 빌드(docker compose build, 하나씩) → up(플랫폼 먼저) → 설정만 바뀐 서비스 restart → DEPLOYED_COMMIT.
# 빌드는 이 호스트에서 하고 레지스트리를 쓰지 않는다 (ADR-0017). 빌드가 전부 끝난 뒤에만 컨테이너를 건드린다. 하나라도 실패하면 떠 있는 것은 그대로다.
# jar 는 이미지 빌드 안에서 만든다 (루트 Dockerfile). Gradle 은 첫 백엔드 이미지에서 한 번만 돈다.
# 빌드 컨텍스트는 git archive HEAD 를 임시 폴더에 푼 것이다. 커밋한 것만 들어간다.
# 되돌리기: 예전 커밋의 내용을 다시 빌드한다 (deploy/README.md "되돌리기").
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
STATE_FILE="${DEPLOYED_COMMIT_FILE:-$ROOT/DEPLOYED_COMMIT}"
export GRADLE_WORKERS="${GRADLE_WORKERS:-2}"
export BUILDX_BUILDER=default
CONFIG_REPO="platform/config-server/src/main/resources/config-repo/"

BACKEND=(config-server discovery-server api-gateway user-service catalog-service inventory-service cart-service order-service payment-service shipping-service display-service)
PLATFORM=(config-server discovery-server)
CONSOLE=console
MODULES=("${BACKEND[@]}" "$CONSOLE")
export CONSOLE_BACKEND_DEFAULT="${CONSOLE_BACKEND_DEFAULT:-mixed}"
CONFIG_CLIENTS=(api-gateway user-service catalog-service inventory-service cart-service order-service payment-service shipping-service display-service)

VERSION_RE='^[0-9]+\.[0-9]+\.[0-9]+$'

die() { echo "deploy: $*" >&2; exit 1; }

usage() { sed -n '4,9p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'; }

ENV_FILE="${ENV_FILE:-}"
BASE=""
FILES_FROM=""
DRY_RUN=0
TARGET_SPEC=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --env-file) ENV_FILE="${2:?--env-file 값이 없다}"; shift 2 ;;
        --base) BASE="${2:?--base 값이 없다}"; shift 2 ;;
        --files-from) FILES_FROM="${2:?--files-from 값이 없다}"; shift 2 ;;
        --dry-run) DRY_RUN=1; shift ;;
        -h|--help) usage; exit 0 ;;
        -*) die "모르는 옵션: $1" ;;
        *) TARGET_SPEC="$1"; shift ;;
    esac
done
TARGET_SPEC="${TARGET_SPEC// /}"

[[ -n "$TARGET_SPEC" ]] || TARGET_SPEC="changed"

declare -A BUILD=()
declare -A RESTART=()
TOPICS=0
COMPOSE_CHANGED=0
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
}

HAS_GIT=0
if git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then HAS_GIT=1; fi
HEAD_SHA=""
if [[ "$HAS_GIT" -eq 1 ]]; then HEAD_SHA="$(git -C "$ROOT" rev-parse HEAD)"; fi

RECORD_STATE=0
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

running() { docker container inspect "commerce-$1" >/dev/null 2>&1; }

# 빌드하지 않는 대상이라도 up 을 걸 것이면 이 호스트에 이미지가 있어야 한다. 없으면 빌드 대상에 더한다 (이미지 이름이 바뀐 뒤의 첫 배포 · docker image prune 뒤).
PLATFORM_UP=()
REST_UP=()
MISSING_IMAGE=()
in_build() { [[ -n "${BUILD[$1]:-}" ]]; }
need_image() {
    if in_build "$1"; then return; fi
    if [[ "$DRY_RUN" -eq 1 ]]; then
        MISSING_IMAGE+=("$1")
    elif ! docker image inspect "commerce-$1" >/dev/null 2>&1; then
        echo "알림: 이미지 commerce-$1 이 이 호스트에 없어 함께 빌드한다."
        BUILD[$1]=1
    fi
}

for s in "${PLATFORM[@]}"; do
    if in_build "$s" || [[ "$COMPOSE_CHANGED" -eq 1 || ${#RESTART[@]} -gt 0 ]]; then PLATFORM_UP+=("$s"); fi
done
for s in "${MODULES[@]}"; do
    if [[ " ${PLATFORM[*]} " == *" $s "* ]]; then continue; fi
    if in_build "$s"; then
        REST_UP+=("$s")
    elif [[ "$COMPOSE_CHANGED" -eq 1 ]]; then
        if [[ "$DRY_RUN" -eq 1 ]] || running "$s"; then
            REST_UP+=("$s")
        else
            echo "알림: $s 는 떠 있지 않아 건너뛴다. 띄우려면 대상으로 골라 배포한다."
        fi
    fi
done
if [[ "$DRY_RUN" -eq 0 && ( ${#BUILD[@]} -gt 0 || ${#RESTART[@]} -gt 0 || "$COMPOSE_CHANGED" -eq 1 ) ]]; then
    for s in "${PLATFORM[@]}"; do
        in_build "$s" || running "$s" || die "$s 가 떠 있지 않다. 처음 배포는 all 로 한다."
    done
fi
for s in "${PLATFORM_UP[@]}" "${REST_UP[@]}"; do need_image "$s"; done

BUILD_LIST=()
RESTART_LIST=()
for s in "${MODULES[@]}"; do
    if in_build "$s"; then
        BUILD_LIST+=("$s")
    elif [[ -n "${RESTART[$s]:-}" ]]; then
        RESTART_LIST+=("$s")
    fi
done

NEW_VERSION=""
if [[ ${#BUILD_LIST[@]} -gt 0 ]]; then
    [[ "$HAS_GIT" -eq 1 ]] || die "git checkout 이 아니다. 배포는 git archive 로 HEAD 를 빌드한다 (deploy/README.md)."
    NEW_VERSION="$(git -C "$ROOT" show HEAD:VERSION 2>/dev/null | tr -d '[:space:]' || true)"
    [[ "$NEW_VERSION" =~ $VERSION_RE ]] || die "HEAD 의 루트 VERSION 이 없거나 x.y.z 가 아니다: '$NEW_VERSION'"
fi

yn() { if [[ "$1" -eq 1 ]]; then echo yes; else echo no; fi; }
echo "plan.build=${BUILD_LIST[*]}"
echo "plan.version=$NEW_VERSION"
echo "plan.restart=${RESTART_LIST[*]}"
echo "plan.topics=$(yn "$TOPICS")"
echo "plan.compose=$(yn "$COMPOSE_CHANGED")"
for f in "${UNMAPPED[@]}"; do echo "경고: 배포 대상을 정하지 못한 파일이다. 필요하면 대상을 직접 골라 다시 배포한다: $f" >&2; done
for n in "${NOTICES[@]}"; do echo "알림: $n"; done

run() {
    if [[ "$DRY_RUN" -eq 1 ]]; then echo "+ $*"; else "$@"; fi
}

NOTHING=1
if [[ ${#BUILD_LIST[@]} -gt 0 || ${#RESTART_LIST[@]} -gt 0 || "$TOPICS" -eq 1 || "$COMPOSE_CHANGED" -eq 1 ]]; then NOTHING=0; fi

if [[ "$NOTHING" -eq 0 ]]; then
    if [[ "$DRY_RUN" -eq 0 ]]; then
        [[ -n "$ENV_FILE" && -r "$ENV_FILE" ]] || die "--env-file 이 없거나 읽을 수 없다."
    else
        ENV_FILE="${ENV_FILE:-<env-file>}"
    fi
    if [[ ${#BUILD_LIST[@]} -gt 0 && -n "$(git -C "$ROOT" status --porcelain --untracked-files=no)" ]]; then
        echo "경고: 커밋하지 않은 변경은 배포에 들어가지 않는다. HEAD ${HEAD_SHA:0:7} (VERSION $NEW_VERSION) 를 빌드한다." >&2
    fi
fi

module_dir() {
    case "$1" in
        config-server|discovery-server|api-gateway) echo "platform/$1" ;;
        *) echo "services/$1" ;;
    esac
}

SRC_DIR=""
cleanup() { if [[ -n "$SRC_DIR" ]]; then rm -rf "$SRC_DIR"; fi; }
trap cleanup EXIT

compose_in() {
    local file="$1/deploy/docker-compose.yml"
    shift
    run docker compose -f "$file" --env-file "$ENV_FILE" "$@"
}

compose() { compose_in "$ROOT" "$@"; }

export_source() {
    if [[ "$DRY_RUN" -eq 1 ]]; then
        SRC_DIR="<src>"
        echo "+ git archive HEAD | tar -x -C <src>"
        return
    fi
    SRC_DIR="$(mktemp -d)"
    git -C "$ROOT" archive HEAD | tar -x -C "$SRC_DIR"
}

build_images() {
    local s tasks=()
    for s in "${BUILD_LIST[@]}"; do
        if is_backend "$s"; then tasks+=(":$(module_dir "$s" | tr '/' ':'):bootJar"); fi
    done
    export GRADLE_TASKS="${tasks[*]}"
    export APP_VERSION="$NEW_VERSION"
    export APP_REVISION="$HEAD_SHA"
    echo "== 이미지 빌드 (하나씩): ${BUILD_LIST[*]}"
    echo "build.gradle_tasks=$GRADLE_TASKS"
    export_source
    for s in "${BUILD_LIST[@]}"; do compose_in "$SRC_DIR" build "$s"; done
}

report_versions() {
    local s v
    for s in "${MODULES[@]}"; do
        v="$(docker inspect -f '{{index .Config.Labels "org.opencontainers.image.version"}}' "commerce-$s" 2>/dev/null || true)"
        echo "deploy.versions $s=${v:-none}"
    done
}

if [[ "$NOTHING" -eq 1 ]]; then
    echo "배포할 것이 없다."
else
    if [[ "$TOPICS" -eq 1 ]]; then
        echo "== Kafka 토픽"
        run bash "$ROOT/infra/kafka/create-topics.sh"
    fi

    if [[ ${#BUILD_LIST[@]} -gt 0 ]]; then build_images; fi
    for s in "${MISSING_IMAGE[@]}"; do echo "+ docker image inspect commerce-$s (없으면 함께 빌드한다)"; done

    echo "== 기동"
    if [[ ${#PLATFORM_UP[@]} -gt 0 ]]; then compose up -d --no-build --pull never --wait "${PLATFORM_UP[@]}"; fi
    if [[ ${#REST_UP[@]} -gt 0 ]]; then compose up -d --no-build --pull never --no-deps "${REST_UP[@]}"; fi

    if [[ ${#RESTART_LIST[@]} -gt 0 ]]; then
        echo "== 설정만 바뀐 서비스 재기동"
        compose restart "${RESTART_LIST[@]}"
    fi

    if [[ "$DRY_RUN" -eq 0 ]]; then report_versions; fi
fi

if [[ "$RECORD_STATE" -eq 1 && -n "$HEAD_SHA" ]]; then
    if [[ "$DRY_RUN" -eq 1 ]]; then
        echo "+ echo $HEAD_SHA > $STATE_FILE"
    else
        echo "$HEAD_SHA" >"$STATE_FILE"
        echo "DEPLOYED_COMMIT = $HEAD_SHA"
    fi
fi
