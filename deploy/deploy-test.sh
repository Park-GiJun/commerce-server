#!/usr/bin/env bash
# deploy/deploy.sh 의 변경 → 대상 매핑, VERSION 태그, 롤백(--tag) 인자를 --dry-run 으로 확인한다. docker · 서버 · 레지스트리가 없어도 돈다.
#   bash deploy/deploy-test.sh
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEPLOY="$ROOT/deploy/deploy.sh"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

ALL_BACKEND="config-server discovery-server api-gateway user-service catalog-service inventory-service cart-service order-service payment-service shipping-service display-service"
CLIENTS="api-gateway user-service catalog-service inventory-service cart-service order-service payment-service shipping-service display-service"
CONFIG_REPO="platform/config-server/src/main/resources/config-repo"
HEAD_TAG="$(git -C "$ROOT" show HEAD:VERSION | tr -d '[:space:]')"

pass=0
fail=0

has() { grep -q -- "$1" <<<"$out"; }
ok() { pass=$((pass + 1)); }
ng() { fail=$((fail + 1)); echo "FAIL $*"; }

plan() {
    printf '%s\n' "$@" >"$TMP/files"
    bash "$DEPLOY" --dry-run --files-from "$TMP/files" changed 2>"$TMP/err"
}

expect() {
    local name="$1" out="$2" key="$3" want="$4" got
    got="$(printf '%s\n' "$out" | sed -n "s/^plan\.$key=//p")"
    if [[ "$got" == "$want" ]]; then ok; else ng "[$name] $key: 기대 '$want', 실제 '$got'"; fi
}

check() {
    local name="$1" build="$2" restart="$3" topics="$4" compose="$5"
    shift 5
    local out
    out="$(plan "$@")"
    expect "$name" "$out" build "$build"
    expect "$name" "$out" pull "$build"
    expect "$name" "$out" restart "$restart"
    expect "$name" "$out" topics "$topics"
    expect "$name" "$out" compose "$compose"
    if [[ -n "$build" ]]; then expect "$name" "$out" tag "$HEAD_TAG"; else expect "$name" "$out" tag ""; fi
}

check "문서만" "" "" no no docs/design/F001-core-commerce-loop.md README.md
check "서비스 하나" "order-service" "" no no services/order-service/src/main/kotlin/A.kt
check "서비스 둘 · 순서는 고정" "user-service cart-service" "" no no services/cart-service/build.gradle.kts services/user-service/src/A.kt
check "플랫폼" "api-gateway" "" no no platform/api-gateway/src/main/kotlin/A.kt
check "libs" "$ALL_BACKEND" "" no no libs/shared/src/main/kotlin/A.kt
check "build-logic" "$ALL_BACKEND" "" no no build-logic/src/main/kotlin/commerce.kotlin.gradle.kts
check "버전 카탈로그" "$ALL_BACKEND" "" no no gradle/libs.versions.toml
check "루트 gradle" "$ALL_BACKEND" "" no no settings.gradle.kts
check "gradle.properties" "$ALL_BACKEND" "" no no gradle.properties
check "Dockerfile" "$ALL_BACKEND" "" no no Dockerfile
check "서비스 설정" "config-server" "payment-service" no no "$CONFIG_REPO/payment-service.yml"
check "공통 설정" "config-server" "$CLIENTS" no no "$CONFIG_REPO/application.yml"
check "공통 설정 + 서비스 코드" "config-server user-service" "api-gateway catalog-service inventory-service cart-service order-service payment-service shipping-service display-service" no no "$CONFIG_REPO/application.yml" services/user-service/src/A.kt
check "토픽" "" "" yes no infra/kafka/topics.txt
check "마이그레이션" "" "" no no infra/db/order/V2__x.sql
check "compose" "" "" no yes deploy/docker-compose.yml
check "이미지 저장소 · 시드 스크립트" "" "" no no infra/storage/init.sh infra/seed/images.sh
check "시드 그림은 콘솔 번들에도 들어 있다" "console" "" no no client/web/src/jsMain/resources/images/products/a.webp
check "시드 데이터 · 스크립트" "" "" no no infra/seed/catalog.json infra/seed/seed.sh infra/seed/dev/catalog.sql infra/seed/README.md
out="$(plan client/web/src/jsMain/resources/images/products/a.webp client/web/src/jsMain/resources/images/products/b.webp infra/seed/catalog.json)"
if [[ "$(grep -c "시드 그림이 바뀌었다" <<<"$out")" -eq 1 ]]; then ok; else ng "[시드 그림] 알림은 한 번만 나온다"; fi
if grep -q "정하지 못한" "$TMP/err"; then ng "[시드 데이터] 경고가 없어야 한다"; else ok; fi
check "콘솔 소스" "console" "" no no client/web/src/jsMain/kotlin/A.kt
check "콘솔의 gradle · Dockerfile 은 백엔드를 빌드하지 않는다" "console" "" no no client/build.gradle.kts client/gradle/libs.versions.toml client/Dockerfile client/gradle.properties client/web/nginx.conf
check "콘솔 문서만" "" "" no no client/README.md
check "콘솔 + 서비스 · 순서는 고정" "catalog-service console" "" no no client/core/src/A.kt services/catalog-service/src/A.kt
check "배포 스크립트 · Jenkinsfile" "" "" no no deploy/deploy.sh Jenkinsfile deploy/nginx/sub.gijun.net.conf deploy/.env.example
check "개발 환경" "" "" no no dev .env.dev.example infra/dev/compose.yml infra/dev/postgres-init.sh
check "VERSION · 훅" "" "" no no VERSION .githooks/pre-commit
check "모르는 파일" "" "" no no some/odd/file.txt

out="$(plan some/odd/file.txt)"
if grep -q "some/odd/file.txt" "$TMP/err"; then ok; else ng "[모르는 파일] 경고가 없다"; fi
out="$(plan infra/db/order/V2__x.sql)"
if has "migrate.sh"; then ok; else ng "[마이그레이션] 알림이 없다"; fi
out="$(plan infra/storage/init.sh client/web/src/jsMain/resources/images/banners/a.webp)"
if has "infra/storage/init.sh --env-file" && has "infra/seed/images.sh --env-file"; then ok; else ng "[이미지 저장소 · 시드 그림] 알림이 없다"; fi

out="$(bash "$DEPLOY" --dry-run "order-service,api-gateway" 2>/dev/null)"
expect "쉼표 목록" "$out" build "api-gateway order-service"
if has "DEPLOYED_COMMIT"; then ng "[쉼표 목록] DEPLOYED_COMMIT 을 갱신하면 안 된다"; else ok; fi

out="$(bash "$DEPLOY" --dry-run all 2>/dev/null)"
expect "all" "$out" build "$ALL_BACKEND console"
expect "all" "$out" pull "$ALL_BACKEND console"
expect "all" "$out" topics "yes"
if has "DEPLOYED_COMMIT"; then ok; else ng "[all] DEPLOYED_COMMIT 갱신이 없다"; fi

if bash "$DEPLOY" --dry-run "nope-service" >/dev/null 2>&1; then ng "[모르는 대상] 실패해야 한다"; else ok; fi

out="$(plan services/order-service/src/A.kt)"
if has "docker buildx build --provenance=false --push --build-arg APP=order-service --build-arg GRADLE_TASKS=:services:order-service:bootJar " \
    && has "-t git.gijun.net/gijunpark/commerce-order-service:$HEAD_TAG -t git.gijun.net/gijunpark/commerce-order-service:latest -f <src>/Dockerfile <src>" \
    && has "git archive HEAD | tar -x" && has "pull order-service" && ! has "up -d --wait"; then
    ok
else
    ng "[서비스 하나] buildx 로 그 모듈의 bootJar 만 빌드해 VERSION 과 latest 를 push 하고 pull 해야 하며 플랫폼을 불필요하게 올리면 안 된다"
fi
expect "서비스 하나" "$out" builder "default"
if has "--builder"; then ng "[서비스 하나] COMMERCE_BUILDER 가 없으면 --builder 를 주면 안 된다"; else ok; fi
if has "docker manifest inspect git.gijun.net/gijunpark/commerce-order-service:$HEAD_TAG"; then ok; else ng "[서비스 하나] push 전에 레지스트리에서 같은 태그를 확인해야 한다"; fi
if has "org.opencontainers.image.version=$HEAD_TAG"; then ok; else ng "[서비스 하나] 이미지에 version 라벨이 없다"; fi
if has "<images.env> \(build\|push\)"; then ng "[서비스 하나] compose 로 빌드 · push 하면 안 된다"; else ok; fi

out="$(COMMERCE_BUILDER=remote bash "$DEPLOY" --dry-run "order-service,cart-service,console" 2>/dev/null)"
expect "빌더 지정" "$out" builder "remote"
if has "docker buildx inspect --bootstrap remote" \
    && [[ "$(grep -c -- "docker buildx build --builder remote --provenance=false --push" <<<"$out")" -eq 3 ]] \
    && [[ "$(grep -c -- "--build-arg GRADLE_TASKS=:services:cart-service:bootJar :services:order-service:bootJar " <<<"$out")" -eq 2 ]]; then
    ok
else
    ng "[빌더 지정] 세 이미지 모두 그 빌더로 빌드하고, 백엔드 둘은 같은 GRADLE_TASKS 를 받아야 한다 (build 단계 공유)"
fi

out="$(plan client/web/src/jsMain/kotlin/A.kt)"
if has "git archive HEAD:client | docker buildx build --provenance=false --push" && has "BACKEND_DEFAULT=mixed" && has "APP_VERSION=$HEAD_TAG" \
    && has "-t git.gijun.net/gijunpark/commerce-console:$HEAD_TAG -t git.gijun.net/gijunpark/commerce-console:latest -\$" && has "pull console" && has "up -d --no-deps console" \
    && ! has "bootJar" && ! has "git archive HEAD | tar" && ! has "up -d --wait"; then
    ok
else
    ng "[콘솔] git archive HEAD:client 로 이미지를 빌드해 push · pull · up 해야 하고 백엔드 빌드 · 플랫폼 기동은 없어야 한다"
fi
if grep -q "정하지 못한" "$TMP/err"; then ng "[콘솔] 대상을 정하지 못했다는 경고가 없어야 한다"; else ok; fi

out="$(bash "$DEPLOY" --dry-run console 2>/dev/null)"
expect "콘솔만 고르기" "$out" build "console"
if has "DEPLOYED_COMMIT"; then ng "[콘솔만 고르기] DEPLOYED_COMMIT 을 바꾸면 안 된다"; else ok; fi

out="$(bash "$DEPLOY" --dry-run --tag 0.3.12 console 2>/dev/null)"
expect "콘솔 롤백" "$out" pull "console"
if has "buildx"; then ng "[콘솔 롤백] 빌드하면 안 된다"; else ok; fi

out="$(plan "$CONFIG_REPO/order-service.yml")"
if has "up -d --wait config-server discovery-server" && has "restart order-service"; then
    ok
else
    ng "[서비스 설정] config-server 를 먼저 올리고 order-service 를 재기동해야 한다"
fi

out="$(bash "$DEPLOY" --dry-run --tag abc1234 "order-service,payment-service" 2>/dev/null)"
expect "롤백" "$out" build ""
expect "롤백" "$out" pull "order-service payment-service"
expect "롤백" "$out" tag "abc1234"
expect "롤백" "$out" topics "no"
expect "롤백" "$out" builder ""
if has "bootJar" || has "buildx" || has "DEPLOYED_COMMIT"; then ng "[롤백] 빌드 · push · DEPLOYED_COMMIT 갱신을 하면 안 된다"; else ok; fi
if has "deploy.tags order-service=abc1234" && has "deploy.tags user-service=<running>"; then ok; else ng "[롤백] 대상은 지정 태그, 나머지는 떠 있는 태그여야 한다"; fi

out="$(bash "$DEPLOY" --dry-run --tag abc1234 all 2>/dev/null)"
expect "롤백 all" "$out" pull "$ALL_BACKEND"
expect "롤백 all" "$out" build ""

out="$(bash "$DEPLOY" --dry-run --tag 0.3.12 order-service 2>/dev/null)"
expect "롤백 VERSION" "$out" tag "0.3.12"
expect "롤백 VERSION" "$out" build ""
if has "docker manifest inspect"; then ng "[롤백] 레지스트리 확인은 빌드할 때만 한다"; else ok; fi

if bash "$DEPLOY" --dry-run --tag 0.3 all >/dev/null 2>&1; then ng "[롤백] x.y.z 가 아닌 버전은 받지 않는다"; else ok; fi
if bash "$DEPLOY" --dry-run --tag v0.3.1 all >/dev/null 2>&1; then ng "[롤백] v 접두어는 받지 않는다"; else ok; fi
if bash "$DEPLOY" --dry-run --tag abc1234 >/dev/null 2>&1; then ng "[롤백] 대상 없이는 실패해야 한다"; else ok; fi
if bash "$DEPLOY" --dry-run --tag abc1234 changed >/dev/null 2>&1; then ng "[롤백] changed 와 함께 쓰면 실패해야 한다"; else ok; fi
if bash "$DEPLOY" --dry-run --tag latest all >/dev/null 2>&1; then ng "[롤백] latest 로는 배포하지 않는다"; else ok; fi
if bash "$DEPLOY" --dry-run --tag abc1234 topics >/dev/null 2>&1; then ng "[롤백] topics 는 대상이 아니다"; else ok; fi

echo "통과 $pass · 실패 $fail"
[[ "$fail" -eq 0 ]]
