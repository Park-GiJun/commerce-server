#!/usr/bin/env node
// infra/seed/catalog.json 에서 로컬 dev 전용 SQL(infra/seed/dev/catalog.sql)을 만든다.
//
//   node infra/seed/dev/generate.mjs           catalog.sql 을 다시 쓴다
//   node infra/seed/dev/generate.mjs --check   catalog.sql 이 catalog.json 과 맞는지만 본다 (어긋나면 exit 1)
//
// 분류 번호는 JSON 에 적힌 순서(깊이 우선)대로 매긴다: C0001 …
// 상품은 seed.sh 와 같은 순서다: 소분류마다 첫 상품부터 한 바퀴씩. 번호 P0001 … 와 등록 · 공개 시각이 그 순서를 따른다.
// 시각은 고정이다. 다시 만들어도 같은 SQL 이 나온다.
// 감사 컬럼: updated_at 은 등록 시각이고 공개된 상품은 공개 시각이다. created_by · updated_by 는 nil UUID 다 (행위자를 모른다, F001 §5 「감사 컬럼」).
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const here = dirname(fileURLToPath(import.meta.url))
const source = join(here, '..', 'catalog.json')
const target = join(here, 'catalog.sql')

const CREATED_AT = Date.parse('2026-12-01T00:00:00Z')
const PUBLISHED_FROM = Date.parse('2026-12-02T00:00:00Z')
const MINUTE = 60_000
const UNKNOWN_ACTOR = '00000000-0000-0000-0000-000000000000'

const text = (value) => (value === null || value === undefined ? 'NULL' : `'${String(value).replaceAll("'", "''")}'`)
const time = (millis) => `'${new Date(millis).toISOString()}'`
const id = (prefix, n) => prefix + String(n).padStart(4, '0')

const categories = []
const listed = []

const walk = (nodes, depth, parentId) => {
    for (const node of nodes) {
        const categoryId = id('C', categories.length + 1)
        categories.push({ categoryId, parentId, depth, name: node.name })
        if (node.children) walk(node.children, depth + 1, categoryId)
        ;(node.products ?? []).forEach((product, round) => {
            if (depth !== 3) throw new Error(`소분류가 아닌 분류에 상품이 있다: ${node.name}`)
            listed.push({ ...product, round, order: listed.length, categoryId })
        })
    }
}
walk(JSON.parse(readFileSync(source, 'utf8')).categories, 1, null)

const products = listed
    .sort((a, b) => a.round - b.round || a.order - b.order)
    .map((product, index) => ({ ...product, productId: id('P', index + 1) }))

const categoryRows = categories.map(
    (c) =>
        `    (${text(c.categoryId)}, ${text(c.parentId)}, ${c.parentId ? c.depth - 1 : 'NULL'}, ${c.depth}, ${text(c.name)}, 'ACTIVE', ${time(CREATED_AT)}, ${text(UNKNOWN_ACTOR)}, ${time(CREATED_AT)}, ${text(UNKNOWN_ACTOR)})`,
)
const productRows = products.map((p, index) => {
    const createdAt = time(CREATED_AT + index * MINUTE)
    const publishedAt = p.published ? time(PUBLISHED_FROM + index * MINUTE) : 'NULL'
    const updatedAt = p.published ? publishedAt : createdAt
    const status = p.published ? 'PUBLISHED' : 'DRAFT'
    return `    (${text(p.productId)}, ${text(p.categoryId)}, 3, ${text(p.name)}, ${text(p.description)}, ${p.price}, ${text(p.imageUrl)}, '${status}', ${createdAt}, ${text(UNKNOWN_ACTOR)}, ${updatedAt}, ${text(UNKNOWN_ACTOR)}, ${publishedAt})`
})
const pairs = (rows, key) => rows.map((row) => `(${text(row[key])}, ${text(row.name)})`).join(', ')

const sql = `-- 생성물이다. 직접 고치지 않는다: node infra/seed/dev/generate.mjs (정본은 infra/seed/catalog.json)
-- 로컬 dev 전용. 조회 화면을 눈으로 보려고 commerce_catalog 에 분류 ${categories.length}개 · 상품 ${products.length}개를 바로 넣는다 (./dev seed).
-- 이벤트를 내지 않는다. inventory · cart · order 의 사본과 재고 행이 생기지 않는다 (infra/seed/dev/README.md).
-- 다시 돌려도 안전하다 (ON CONFLICT DO NOTHING). 같은 번호가 다른 이름으로 이미 있으면 아무것도 넣지 않고 멈춘다.

BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM category c
        JOIN (VALUES ${pairs(categories, 'categoryId')}) AS seed (id, name) ON seed.id = c.category_id
        WHERE c.name <> seed.name
    ) OR EXISTS (
        SELECT 1 FROM product p
        JOIN (VALUES ${pairs(products, 'productId')}) AS seed (id, name) ON seed.id = p.product_id
        WHERE p.name <> seed.name
    ) THEN
        RAISE EXCEPTION 'dev 시드의 번호가 다른 분류 · 상품에 이미 쓰였다. 빈 DB 에서 다시 한다: ./dev reset && ./dev seed';
    END IF;
END $$;

INSERT INTO category (category_id, parent_id, parent_depth, depth, name, status, created_at, created_by, updated_at, updated_by) VALUES
${categoryRows.join(',\n')}
ON CONFLICT DO NOTHING;

INSERT INTO product (product_id, category_id, category_depth, name, description, price, image_url, status, created_at, created_by, updated_at, updated_by, published_at) VALUES
${productRows.join(',\n')}
ON CONFLICT DO NOTHING;

SELECT setval('category_id_seq', GREATEST((SELECT last_value FROM category_id_seq), ${categories.length}));
SELECT setval('product_id_seq', GREATEST((SELECT last_value FROM product_id_seq), ${products.length}));

COMMIT;
`

if (process.argv.includes('--check')) {
    const current = readFileSync(target, 'utf8').replaceAll('\r\n', '\n')
    if (current !== sql) {
        console.error('infra/seed/dev/catalog.sql 이 infra/seed/catalog.json 과 어긋난다. node infra/seed/dev/generate.mjs 로 다시 만든다')
        process.exit(1)
    }
    console.log(`맞다: 분류 ${categories.length} · 상품 ${products.length}`)
} else {
    writeFileSync(target, sql)
    console.log(`infra/seed/dev/catalog.sql: 분류 ${categories.length} · 상품 ${products.length}`)
}
