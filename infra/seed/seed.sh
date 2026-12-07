#!/usr/bin/env bash
# infra/seed/catalog.json 의 분류 · 상품 · 재고를 gateway 의 관리자 API 로 넣는다 (F001 §6 · §8.1).
#
# DB 에 직접 넣지 않는다. 상품 공개가 catalog.product.published.v1 을 내야 inventory · cart · order 의 사본이 생긴다 (F001 §9-3).
# 순서: 로그인 → 분류(대 → 중 → 소) → 상품 등록(DRAFT) → 공개 → 입고.
#
# 여러 번 실행해도 안전하다.
#   - 분류는 같은 상위 분류 아래의 이름으로, 상품은 이름으로 찾아 이미 있으면 만들지 않는다.
#   - 이미 공개한 상품은 다시 공개하지 않는다.
#   - 입고의 Idempotency-Key 는 "seed-<slug>" 다. 같은 키 · 같은 수량은 다시 더해지지 않는다 (F001 §6 멱등).
#     catalog.json 의 stock 을 바꾼 뒤 다시 돌리면 422 IDEMPOTENCY_KEY_REUSED 가 오고, 그 상품은 "어긋남"으로 세고 넘어간다.
#
# 필요한 것: bash, curl, jq.
#
# 사용:
#   SEED_BASE_URL=<gateway 주소> SEED_ADMIN_EMAIL=<관리자 이메일> SEED_ADMIN_PASSWORD=<비밀번호> bash infra/seed/seed.sh
#   bash infra/seed/seed.sh --dry-run     서버에 보내지 않고 보낼 요청을 순서대로 적는다 (env 가 없어도 된다)
#
# env (기본값이 없다. 없으면 실패한다):
#   SEED_BASE_URL         gateway 주소. 끝의 / 는 뺀다
#   SEED_ADMIN_EMAIL      ADMIN 역할로 가입해 둔 회원의 이메일 (F001 §5.1 commerce.user.admin-emails)
#   SEED_ADMIN_PASSWORD   그 회원의 비밀번호
# env (저장소가 정한 값이라 기본값이 있다):
#   SEED_FILE             넣을 데이터. 기본 infra/seed/catalog.json
#   SEED_STOCK_WAIT       공개 뒤 재고 행이 생기기를 기다리는 횟수(1초 간격). 기본 30
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SEED_FILE="${SEED_FILE:-$HERE/catalog.json}"
STOCK_WAIT="${SEED_STOCK_WAIT:-30}"
PAGE_SIZE=50
DRY_RUN=0

die() { echo "seed: $*" >&2; exit 1; }
say() { echo "seed: $*"; }

while [[ $# -gt 0 ]]; do
    case "$1" in
        --dry-run) DRY_RUN=1; shift ;;
        -h|--help) sed -n '2,27p' "${BASH_SOURCE[0]}"; exit 0 ;;
        *) die "모르는 인자: $1 (--help 참고)" ;;
    esac
done

command -v jq >/dev/null 2>&1 || die "jq 가 필요하다"
[[ -r "$SEED_FILE" ]] || die "읽을 수 없다: $SEED_FILE"
[[ "$STOCK_WAIT" =~ ^[0-9]+$ ]] || die "SEED_STOCK_WAIT 는 0 이상의 정수다: $STOCK_WAIT"

j() { jq "$@" | tr -d '\r'; }

check_file() {
    local problems
    problems="$(j -r '
        def chars: explode | length;
        [ .categories[] as $l | $l.children[] as $m | $m.children[] as $s | $s.products[]
          | {l: $l.name, m: $m.name, s: $s.name, p: .} ] as $rows
        | [ (.categories[] | .name, (.children[] | .name, (.children[] | .name)))
            | select((chars < 1) or (chars > 30)) | "분류 이름은 1~30자다: \(.)" ]
        + [ $rows[].p | select((.name | chars) < 1 or (.name | chars) > 100) | "상품 이름은 1~100자다: \(.slug)" ]
        + [ $rows[].p | select((.description | chars) > 1000) | "상품 설명은 0~1,000자다: \(.slug)" ]
        + [ $rows[].p | select((.price | type) != "number" or .price <= 0 or .price != (.price | floor)) | "가격은 0보다 큰 정수다: \(.slug)" ]
        + [ $rows[].p | select((.stock | type) != "number" or .stock < 0 or .stock != (.stock | floor)) | "재고는 0 이상의 정수다: \(.slug)" ]
        + [ $rows[].p | select(.slug | test("^[a-z0-9]+(-[a-z0-9]+)*$") | not) | "slug 는 영문 소문자 · 숫자 · 하이픈이다: \(.slug)" ]
        + [ $rows[].p | select(.imageUrl != null and .imageUrl != "/images/products/\(.slug).webp") | "imageUrl 은 /images/products/<slug>.webp 다: \(.slug)" ]
        + [ $rows | group_by(.p.name)[] | select(length > 1) | "상품 이름이 겹친다: \(.[0].p.name)" ]
        + [ $rows | group_by(.p.slug)[] | select(length > 1) | "slug 가 겹친다: \(.[0].p.slug)" ]
        + [ .categories | group_by(.name)[] | select(length > 1) | "대분류 이름이 겹친다: \(.[0].name)" ]
        + [ .categories[] | .children | group_by(.name)[] | select(length > 1) | "중분류 이름이 겹친다: \(.[0].name)" ]
        + [ .categories[].children[] | .children | group_by(.name)[] | select(length > 1) | "소분류 이름이 겹친다: \(.[0].name)" ]
        | .[]
    ' "$SEED_FILE")" || die "catalog.json 을 읽지 못했다 (대 → 중 → 소 → products 의 꼴인지 본다)"
    if [[ -n "$problems" ]]; then
        echo "$problems" >&2
        die "catalog.json 이 규칙에 어긋난다 (F001 §2)"
    fi
}

category_rows() {
    j -c '
        .categories[] as $l
        | {depth: 1, path: [$l.name]},
          ($l.children[] as $m
            | {depth: 2, path: [$l.name, $m.name]},
              ($m.children[] | {depth: 3, path: [$l.name, $m.name, .name]}))
    ' "$SEED_FILE"
}

product_rows() {
    j -c '
        [ .categories[] as $l | $l.children[] as $m | $m.children[] as $s
          | $s.products | to_entries[]
          | .value + {round: .key, path: [$l.name, $m.name, $s.name]} ]
        | to_entries | sort_by([.value.round, .key]) | .[].value
    ' "$SEED_FILE"
}

check_file

if [[ "$DRY_RUN" -eq 1 ]]; then
    say "dry-run: 서버에 보내지 않는다 ($SEED_FILE)"
    echo "POST /api/auth/login"
    echo "GET  /api/admin/categories"
    while IFS= read -r row; do
        echo "POST /api/admin/categories  $(j -r '"depth \(.depth)  \(.path | join(" > "))"' <<<"$row")"
    done < <(category_rows)
    echo "GET  /api/admin/products?size=$PAGE_SIZE (끝 페이지까지)"
    while IFS= read -r row; do
        slug="$(j -r '.slug' <<<"$row")"
        echo "POST /api/admin/products  $(j -r '"\(.name)  \(.price)원  \(.path | join(" > "))  \(.imageUrl // "(그림 없음)")"' <<<"$row")"
        if [[ "$(j -r '.published' <<<"$row")" == "true" ]]; then
            echo "POST /api/admin/products/{productId}/publish  $slug"
            stock="$(j -r '.stock' <<<"$row")"
            if [[ "$stock" -gt 0 ]]; then
                echo "POST /api/admin/inventory/{productId}/receipts  Idempotency-Key: seed-$slug  quantity $stock"
            fi
        fi
    done < <(product_rows)
    say "분류 $(category_rows | wc -l | tr -d ' ')개, 상품 $(product_rows | wc -l | tr -d ' ')개"
    exit 0
fi

command -v curl >/dev/null 2>&1 || die "curl 이 필요하다"
: "${SEED_BASE_URL:?SEED_BASE_URL 이 필요하다 (gateway 주소)}"
: "${SEED_ADMIN_EMAIL:?SEED_ADMIN_EMAIL 이 필요하다 (관리자 이메일)}"
: "${SEED_ADMIN_PASSWORD:?SEED_ADMIN_PASSWORD 가 필요하다}"
BASE="${SEED_BASE_URL%/}"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
BODY="$WORK/body"
TOKEN=""
STATUS=""

call() {
    local method="$1" path="$2" data="${3:-}" key="${4:-}"
    local args=(-sS -o "$BODY" -w '%{http_code}' -X "$method" -H 'Accept: application/json')
    [[ -n "$TOKEN" ]] && args+=(-H "Authorization: Bearer $TOKEN")
    [[ -n "$key" ]] && args+=(-H "Idempotency-Key: $key")
    : >"$BODY"
    if [[ -n "$data" ]]; then
        STATUS="$(printf '%s' "$data" | curl "${args[@]}" -H 'Content-Type: application/json' --data-binary @- "$BASE$path")" \
            || die "$method $path: 서버에 닿지 못했다"
    else
        STATUS="$(curl "${args[@]}" "$BASE$path" </dev/null)" || die "$method $path: 서버에 닿지 못했다"
    fi
}

expect() {
    local wanted="$1" what="$2"
    [[ " $wanted " == *" $STATUS "* ]] && return 0
    echo "seed: $what: HTTP $STATUS (기대 $wanted)" >&2
    head -c 2000 "$BODY" >&2 || true
    echo >&2
    exit 1
}

field() { j -r "$1 // empty" "$BODY"; }

say "로그인"
call POST /api/auth/login "$(jq -n --arg e "$SEED_ADMIN_EMAIL" --arg p "$SEED_ADMIN_PASSWORD" '{email: $e, password: $p}')"
expect "200" "로그인"
TOKEN="$(field '.accessToken')"
[[ -n "$TOKEN" ]] || die "로그인 응답에 accessToken 이 없다"

say "분류"
call GET /api/admin/categories
expect "200" "분류 조회"
TREE="$WORK/tree.json"
j -c 'if type == "array" then . else (.items // .categories // []) end' "$BODY" >"$TREE"

find_category() {
    jq -r --argjson path "$1" '
        def step($nodes; $names):
            if ($names | length) == 0 then empty
            else ($nodes // [] | map(select(.name == $names[0])) | first) as $hit
                | if $hit == null then empty
                  elif ($names | length) == 1 then "\($hit.categoryId) \($hit.status // "ACTIVE")"
                  else step($hit.children; $names[1:]) end
            end;
        step(.; $path)
    ' "$TREE" | tr -d '\r'
}

declare -A CATEGORY_ID
created_categories=0
while IFS= read -r row; do
    path="$(j -c '.path' <<<"$row")"
    shown="$(j -r '.path | join(" > ")' <<<"$row")"
    name="$(j -r '.path | last' <<<"$row")"
    parent_path="$(j -c '.path[:-1]' <<<"$row")"
    found="$(find_category "$path")"
    if [[ -n "$found" ]]; then
        read -r id status <<<"$found"
        [[ "$status" == "ACTIVE" ]] || die "분류가 비활성이다: $shown ($id). 비활성 분류에는 상품을 넣지 못한다 (F001 §2)"
        CATEGORY_ID["$path"]="$id"
        continue
    fi
    if [[ "$parent_path" == "[]" ]]; then
        body="$(jq -n --arg n "$name" '{name: $n}')"
    else
        body="$(jq -n --arg n "$name" --arg p "${CATEGORY_ID[$parent_path]}" '{name: $n, parentId: $p}')"
    fi
    call POST /api/admin/categories "$body"
    expect "201" "분류 생성 ($shown)"
    id="$(field '.categoryId')"
    [[ -n "$id" ]] || die "분류 생성 응답에 categoryId 가 없다: $shown"
    CATEGORY_ID["$path"]="$id"
    created_categories=$((created_categories + 1))
    echo "  + $shown ($id)"
done < <(category_rows)

say "상품 목록 읽기"
EXISTING="$WORK/products.jsonl"
: >"$EXISTING"
cursor=""
while :; do
    query="size=$PAGE_SIZE"
    [[ -n "$cursor" ]] && query="$query&cursor=$(jq -rn --arg c "$cursor" '$c | @uri' | tr -d '\r')"
    call GET "/api/admin/products?$query"
    expect "200" "상품 목록"
    j -c '.items[] | {productId, name, status}' "$BODY" >>"$EXISTING"
    cursor="$(field '.nextCursor')"
    [[ -n "$cursor" ]] || break
done

existing_product() {
    jq -r --arg n "$1" 'select(.name == $n) | "\(.productId) \(.status)"' "$EXISTING" | tr -d '\r' | head -n 1
}

say "상품"
created=0
published=0
received=0
skipped=0
mismatched=0
RECEIPTS="$WORK/receipts.tsv"
: >"$RECEIPTS"
while IFS= read -r row; do
    name="$(j -r '.name' <<<"$row")"
    slug="$(j -r '.slug' <<<"$row")"
    path="$(j -c '.path' <<<"$row")"
    want_published="$(j -r '.published' <<<"$row")"
    stock="$(j -r '.stock' <<<"$row")"
    found="$(existing_product "$name")"
    if [[ -n "$found" ]]; then
        read -r id status <<<"$found"
        skipped=$((skipped + 1))
    else
        body="$(jq -c --arg c "${CATEGORY_ID[$path]}" \
            '{categoryId: $c, name, description, price} + (if .imageUrl == null then {} else {imageUrl} end)' <<<"$row")"
        call POST /api/admin/products "$body"
        expect "201" "상품 등록 ($name)"
        id="$(field '.productId')"
        [[ -n "$id" ]] || die "상품 등록 응답에 productId 가 없다: $name"
        status="DRAFT"
        created=$((created + 1))
        echo "  + $name ($id)"
    fi
    [[ "$want_published" == "true" ]] || continue
    if [[ "$status" == "DRAFT" ]]; then
        call POST "/api/admin/products/$id/publish"
        expect "200" "상품 공개 ($name)"
        published=$((published + 1))
    fi
    [[ "$stock" -gt 0 ]] && printf '%s\t%s\t%s\t%s\n' "$id" "$slug" "$stock" "$name" >>"$RECEIPTS"
done < <(product_rows)

say "입고"
while IFS=$'\t' read -r id slug stock name; do
    body="$(jq -n --argjson q "$stock" '{quantity: $q}')"
    tries=0
    while :; do
        call POST "/api/admin/inventory/$id/receipts" "$body" "seed-$slug"
        [[ "$STATUS" == "404" && "$tries" -lt "$STOCK_WAIT" ]] || break
        tries=$((tries + 1))
        sleep 1
    done
    case "$STATUS" in
        200) received=$((received + 1)) ;;
        422)
            mismatched=$((mismatched + 1))
            echo "  ! $name ($id): 같은 키로 다른 수량이 이미 입고됐다. catalog.json 의 stock($stock)과 어긋난다" >&2
            ;;
        404) die "입고 ($name, $id): 재고 행이 ${STOCK_WAIT}초 안에 생기지 않았다. inventory 가 catalog.product.published.v1 을 받는지 본다 (F001 §8.1)" ;;
        *) expect "200" "입고 ($name)" ;;
    esac
done <"$RECEIPTS"

say "끝: 분류 +$created_categories, 상품 +$created (이미 있던 것 $skipped), 공개 $published, 입고 요청 $received, 어긋남 $mismatched"
[[ "$mismatched" -eq 0 ]] || exit 1
