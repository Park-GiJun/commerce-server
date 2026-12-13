#!/usr/bin/env bash
# infra/seed/display.json 의 기획전 · 배너 · 띠를 display-service 의 관리자 API 로 넣는다 (F002 §6).
#
# 임시 길이다. 관리자 로그인이 gateway 에 연결될 때까지 gateway 를 거치지 않고 display-service 에 직접 보내고,
# 행위자는 X-User-Id 헤더로 싣는다. 로그인이 생기면 seed.sh 처럼 gateway + 토큰으로 바꾼다 (infra/seed/README.md).
#
# 순서: catalog 의 공개 상품 읽기(이름 → productId) → 이미 있는 기획전 · 행사 읽기 → 기획전 → 배너 → 띠.
# 기획전의 상품은 display 의 상품 사본에 있어야 한다. 사본 채우기가 끝난 뒤에 돌린다 (F002 §5.5).
#
# 여러 번 실행해도 안전하다.
#   - 기획전은 제목으로, 행사는 자리(BANNER · STRIP)와 제목으로 찾아 이미 있으면 만들지 않는다.
#   - 공개 · 종료는 상태가 그 앞 단계일 때만 보낸다.
#   - 기간은 처음 만들 때의 시각 기준이다. 다시 돌려도 이미 있는 것의 기간은 바뀌지 않는다.
#
# 필요한 것: bash, curl, jq.
#
# 사용:
#   SEED_BASE_URL=<display-service 주소> SEED_CATALOG_URL=<catalog-service 또는 gateway 주소> SEED_ACTOR_ID=<관리자 회원 ID> bash infra/seed/display.sh
#   bash infra/seed/display.sh --dry-run     서버에 보내지 않고 보낼 요청을 순서대로 적는다 (env 가 없어도 된다)
#
# env (기본값이 없다. 없으면 실패한다):
#   SEED_BASE_URL       display-service 주소. 끝의 / 는 뺀다
#   SEED_CATALOG_URL    공개 상품 목록(GET /api/products)을 읽을 주소. catalog-service 또는 gateway
#   SEED_ACTOR_ID       감사 컬럼에 남을 관리자 회원 ID (UUID)
# env (저장소가 정한 값이라 기본값이 있다):
#   SEED_DISPLAY_FILE   넣을 데이터. 기본 infra/seed/display.json
#   SEED_FILE           slug 를 상품 이름으로 바꿀 때 읽는 상품 시드. 기본 infra/seed/catalog.json
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DISPLAY_FILE="${SEED_DISPLAY_FILE:-$HERE/display.json}"
CATALOG_FILE="${SEED_FILE:-$HERE/catalog.json}"
PAGE_SIZE=50
DAY=86400
BANNER_PATH="/images/banners/"
EXHIBITION_PATH="/exhibitions/"
DRY_RUN=0

die() { echo "display-seed: $*" >&2; exit 1; }
say() { echo "display-seed: $*"; }

while [[ $# -gt 0 ]]; do
    case "$1" in
        --dry-run) DRY_RUN=1; shift ;;
        -h|--help) sed -n '2,28p' "${BASH_SOURCE[0]}"; exit 0 ;;
        *) die "모르는 인자: $1 (--help 참고)" ;;
    esac
done

command -v jq >/dev/null 2>&1 || die "jq 가 필요하다"
[[ -r "$DISPLAY_FILE" ]] || die "읽을 수 없다: $DISPLAY_FILE"
[[ -r "$CATALOG_FILE" ]] || die "읽을 수 없다: $CATALOG_FILE"

j() { jq "$@" | tr -d '\r'; }

check_file() {
    local problems
    problems="$(j -r --slurpfile catalog "$CATALOG_FILE" '
        def chars: explode | length;
        ([ $catalog[0].categories[].children[].children[].products[] | select(.published) | .slug ]) as $slugs
        | [ .exhibitions[] | select((.title | chars) < 1 or (.title | chars) > 60) | "기획전 제목은 1~60자다: \(.title)" ]
        + [ .exhibitions[] | select((.description | chars) > 500) | "기획전 설명은 500자 이하다: \(.title)" ]
        + [ .exhibitions[] | select((.products | length) < 1 or (.products | length) > 20) | "기획전의 상품은 1~20개다: \(.title)" ]
        + [ .exhibitions[] | select((.products | unique | length) != (.products | length)) | "기획전에 같은 상품이 두 번 있다: \(.title)" ]
        + [ .exhibitions[] | .title as $t | .products[] | select(. as $s | $slugs | index($s) | not) | "catalog.json 에 공개 상품으로 없는 slug: \(.) (\($t))" ]
        + [ .exhibitions[] | select(.banner != null and (.banner | test("^[a-z0-9]+(-[a-z0-9]+)*$") | not)) | "배너 그림 이름은 영문 소문자 · 숫자 · 하이픈이다: \(.title)" ]
        + [ (.exhibitions[], .strips[]) | select((.lastsDays | type) != "number" or .lastsDays < 1 or (.startsInDays | type) != "number") | "기간이 잘못됐다: \(.title)" ]
        + [ (.exhibitions[], .strips[]) | select(.startsInDays + .lastsDays <= 0) | "넣는 순간 이미 끝난 기간이다: \(.title)" ]
        + [ .exhibitions | group_by(.title)[] | select(length > 1) | "기획전 제목이 겹친다: \(.[0].title)" ]
        + [ .strips[] | select((.title | chars) < 1 or (.title | chars) > 60) | "띠 제목은 1~60자다: \(.title)" ]
        + [ .strips | group_by(.title)[] | select(length > 1) | "띠 제목이 겹친다: \(.[0].title)" ]
        + [ ([ .exhibitions[].title ]) as $titles | .strips[] | select(.linkTo != null and (.linkTo as $l | $titles | index($l) | not)) | "띠가 가리키는 기획전이 없다: \(.linkTo)" ]
        | .[]
    ' "$DISPLAY_FILE")" || die "display.json 을 읽지 못했다 (exhibitions · strips 의 꼴인지 본다)"
    if [[ -n "$problems" ]]; then
        echo "$problems" >&2
        die "display.json 이 규칙에 어긋난다 (F002 §2 · §5)"
    fi
}

exhibition_rows() { j -c '.exhibitions[]' "$DISPLAY_FILE"; }
strip_rows() { j -c '.strips[]' "$DISPLAY_FILE"; }

check_file

if [[ "$DRY_RUN" -eq 1 ]]; then
    say "dry-run: 서버에 보내지 않는다 ($DISPLAY_FILE)"
    echo "GET  <catalog>/api/products?size=$PAGE_SIZE (끝 페이지까지)"
    echo "GET  /api/admin/display/exhibitions?size=$PAGE_SIZE (끝 페이지까지)"
    echo "GET  /api/admin/display/promotions?size=$PAGE_SIZE (끝 페이지까지)"
    while IFS= read -r row; do
        echo "POST /api/admin/display/exhibitions  $(j -r '"\(.title)  \(.startsInDays)일 뒤부터 \(.lastsDays)일  순서 \(.displayOrder)  상품 \(.products | length)개"' <<<"$row")"
        [[ "$(j -r '.published' <<<"$row")" == "true" ]] && echo "POST /api/admin/display/exhibitions/{exhibitionId}/publish"
        banner="$(j -r '.banner // empty' <<<"$row")"
        if [[ -n "$banner" ]]; then
            echo "POST /api/admin/display/promotions  BANNER  $(j -r '.title' <<<"$row")  $BANNER_PATH$banner.webp → $EXHIBITION_PATH{exhibitionId}"
            echo "POST /api/admin/display/promotions/{promotionId}/publish"
        fi
    done < <(exhibition_rows)
    while IFS= read -r row; do
        echo "POST /api/admin/display/promotions  STRIP  $(j -r '"\(.title)  \(.lastsDays)일  → \(.linkTo // "(연결 없음)")"' <<<"$row")"
        echo "POST /api/admin/display/promotions/{promotionId}/publish"
        [[ "$(j -r '.ended' <<<"$row")" == "true" ]] && echo "POST /api/admin/display/promotions/{promotionId}/end"
    done < <(strip_rows)
    say "기획전 $(exhibition_rows | wc -l | tr -d ' ')개, 배너 $(j -r '[.exhibitions[] | select(.banner != null)] | length' "$DISPLAY_FILE")개, 띠 $(strip_rows | wc -l | tr -d ' ')개"
    exit 0
fi

command -v curl >/dev/null 2>&1 || die "curl 이 필요하다"
: "${SEED_BASE_URL:?SEED_BASE_URL 이 필요하다 (display-service 주소)}"
: "${SEED_CATALOG_URL:?SEED_CATALOG_URL 이 필요하다 (catalog-service 또는 gateway 주소)}"
: "${SEED_ACTOR_ID:?SEED_ACTOR_ID 가 필요하다 (관리자 회원 ID)}"
BASE="${SEED_BASE_URL%/}"
CATALOG="${SEED_CATALOG_URL%/}"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
BODY="$WORK/body"
STATUS=""

call() {
    local method="$1" url="$2" data="${3:-}"
    local args=(-sS -o "$BODY" -w '%{http_code}' -X "$method" -H 'Accept: application/json' -H 'X-API-Version: 1')
    [[ "$url" == "$BASE"* ]] && args+=(-H "X-User-Id: $SEED_ACTOR_ID")
    : >"$BODY"
    if [[ -n "$data" ]]; then
        STATUS="$(printf '%s' "$data" | curl "${args[@]}" -H 'Content-Type: application/json' --data-binary @- "$url")" \
            || die "$method ${url#*://*/}: 서버에 닿지 못했다"
    else
        STATUS="$(curl "${args[@]}" "$url" </dev/null)" || die "$method ${url#*://*/}: 서버에 닿지 못했다"
    fi
}

expect() {
    local wanted="$1" what="$2"
    [[ " $wanted " == *" $STATUS "* ]] && return 0
    echo "display-seed: $what: HTTP $STATUS (기대 $wanted)" >&2
    head -c 2000 "$BODY" >&2 || true
    echo >&2
    exit 1
}

field() { j -r "(.data // .) | $1 // empty" "$BODY"; }

read_pages() {
    local url="$1" filter="$2" out="$3" what="$4" cursor="" query
    : >"$out"
    while :; do
        query="size=$PAGE_SIZE"
        [[ -n "$cursor" ]] && query="$query&cursor=$(jq -rn --arg c "$cursor" '$c | @uri' | tr -d '\r')"
        call GET "$url?$query"
        expect "200" "$what"
        j -c "(.data // .) | .items[] | $filter" "$BODY" >>"$out"
        cursor="$(field '.nextCursor')"
        [[ -n "$cursor" ]] || break
    done
}

iso() { jq -rn --argjson t "$1" '$t | todate' | tr -d '\r'; }

say "공개 상품 읽기"
PRODUCTS="$WORK/products.jsonl"
read_pages "$CATALOG/api/products" '{productId, name}' "$PRODUCTS" "상품 목록"

say "이미 있는 기획전 · 행사 읽기"
EXHIBITIONS="$WORK/exhibitions.jsonl"
PROMOTIONS="$WORK/promotions.jsonl"
read_pages "$BASE/api/admin/display/exhibitions" '{exhibitionId, title, status}' "$EXHIBITIONS" "기획전 목록"
read_pages "$BASE/api/admin/display/promotions" '{promotionId, placement, title, status}' "$PROMOTIONS" "행사 목록"

existing_exhibition() {
    jq -r --arg t "$1" 'select(.title == $t) | "\(.exhibitionId) \(.status)"' "$EXHIBITIONS" | tr -d '\r' | head -n 1
}

existing_promotion() {
    jq -r --arg p "$1" --arg t "$2" 'select(.placement == $p and .title == $t) | "\(.promotionId) \(.status)"' "$PROMOTIONS" | tr -d '\r' | head -n 1
}

NOW="$(date -u +%s)"
created=0
skipped=0
published=0
ended=0

ensure_promotion() {
    local placement="$1" title="$2" body="$3" want_ended="$4" found id status
    found="$(existing_promotion "$placement" "$title")"
    if [[ -n "$found" ]]; then
        read -r id status <<<"$found"
        skipped=$((skipped + 1))
    else
        call POST "$BASE/api/admin/display/promotions" "$body"
        expect "201" "행사 생성 ($placement, $title)"
        id="$(field '.promotionId')"
        [[ -n "$id" ]] || die "행사 생성 응답에 promotionId 가 없다: $title"
        status="DRAFT"
        created=$((created + 1))
        echo "  + $placement $title ($id)"
    fi
    if [[ "$status" == "DRAFT" ]]; then
        call POST "$BASE/api/admin/display/promotions/$id/publish"
        expect "200" "행사 공개 ($title)"
        status="PUBLISHED"
        published=$((published + 1))
    fi
    if [[ "$want_ended" == "true" && "$status" == "PUBLISHED" ]]; then
        call POST "$BASE/api/admin/display/promotions/$id/end"
        expect "200" "행사 종료 ($title)"
        ended=$((ended + 1))
    fi
}

say "기획전 · 배너"
declare -A EXHIBITION_ID
while IFS= read -r row; do
    title="$(j -r '.title' <<<"$row")"
    starts=$((NOW + $(j -r '.startsInDays' <<<"$row") * DAY))
    ends=$((starts + $(j -r '.lastsDays' <<<"$row") * DAY))
    found="$(existing_exhibition "$title")"
    if [[ -n "$found" ]]; then
        read -r id status <<<"$found"
        skipped=$((skipped + 1))
    else
        resolved="$(jq -c --slurpfile catalog "$CATALOG_FILE" --slurpfile products "$PRODUCTS" '
            ([ $catalog[0].categories[].children[].children[].products[] | {key: .slug, value: .name} ] | from_entries) as $names
            | ([ $products[] | {key: .name, value: .productId} ] | from_entries) as $ids
            | [ .products[] | {slug: ., name: $names[.], id: $ids[$names[.]]} ]
        ' <<<"$row" | tr -d '\r')"
        missing="$(j -r '[ .[] | select(.id == null) | "\(.name) (\(.slug))" ] | join(", ")' <<<"$resolved")"
        [[ -z "$missing" ]] || die "공개 상품에 없다: $missing. 상품 시드를 먼저 넣는다 ($title)"
        ids="$(j -c '[ .[].id ]' <<<"$resolved")"
        body="$(jq -c --arg s "$(iso "$starts")" --arg e "$(iso "$ends")" --argjson p "$ids" \
            '{title, description, startsAt: $s, endsAt: $e, displayOrder, productIds: $p}' <<<"$row")"
        call POST "$BASE/api/admin/display/exhibitions" "$body"
        if [[ "$STATUS" == "422" ]]; then
            head -c 2000 "$BODY" >&2 || true
            echo >&2
            die "기획전 생성 ($title): 상품이 display 의 상품 사본에 없다. 사본 채우기가 끝났는지 본다 (F002 §5.5)"
        fi
        expect "201" "기획전 생성 ($title)"
        id="$(field '.exhibitionId')"
        [[ -n "$id" ]] || die "기획전 생성 응답에 exhibitionId 가 없다: $title"
        status="DRAFT"
        created=$((created + 1))
        echo "  + 기획전 $title ($id)"
    fi
    EXHIBITION_ID["$title"]="$id"
    if [[ "$(j -r '.published' <<<"$row")" == "true" && "$status" == "DRAFT" ]]; then
        call POST "$BASE/api/admin/display/exhibitions/$id/publish"
        expect "200" "기획전 공개 ($title)"
        published=$((published + 1))
    fi
    banner="$(j -r '.banner // empty' <<<"$row")"
    if [[ -n "$banner" ]]; then
        body="$(jq -c --arg s "$(iso "$starts")" --arg e "$(iso "$ends")" --arg b "$banner" --arg x "$id" --arg bp "${BANNER_PATH#/}" --arg xp "${EXHIBITION_PATH#/}" \
            '{placement: "BANNER", title, imageUrl: ("/" + $bp + $b + ".webp"), linkUrl: ("/" + $xp + $x), startsAt: $s, endsAt: $e, displayOrder}' <<<"$row")"
        ensure_promotion BANNER "$title" "$body" false
    fi
done < <(exhibition_rows)

say "띠"
while IFS= read -r row; do
    title="$(j -r '.title' <<<"$row")"
    starts=$((NOW + $(j -r '.startsInDays' <<<"$row") * DAY))
    ends=$((starts + $(j -r '.lastsDays' <<<"$row") * DAY))
    link_to="$(j -r '.linkTo // empty' <<<"$row")"
    linked=""
    [[ -n "$link_to" ]] && linked="${EXHIBITION_ID[$link_to]}"
    body="$(jq -c --arg s "$(iso "$starts")" --arg e "$(iso "$ends")" --arg x "$linked" --arg xp "${EXHIBITION_PATH#/}" \
        '{placement: "STRIP", title, startsAt: $s, endsAt: $e} + (if $x == "" then {} else {linkUrl: ("/" + $xp + $x)} end)' <<<"$row")"
    ensure_promotion STRIP "$title" "$body" "$(j -r '.ended' <<<"$row")"
done < <(strip_rows)

say "끝: 만든 것 $created, 이미 있던 것 $skipped, 공개 $published, 종료 $ended"
