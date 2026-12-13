-- 감사 컬럼 (docs/design/F001-core-commerce-loop.md §5 「감사 컬럼」, docs/adr/0016-audit-columns-on-human-edited-tables.md).
-- category · product 에 created_by · updated_at · updated_by 를 더한다. created_at 은 이미 있는 것을 쓴다.
-- _by 는 행위자의 회원 ID(UUID 문자열)다. 회원은 commerce_user 에 있어 FK 를 두지 않는다. 값의 꼴은 앱의 UserId 가 검증한다.
-- 값은 앱이 넣는다. 기본값 · 트리거를 두지 않는다. DB 는 updated_at >= created_at 만 지킨다.
-- 행이 있어도 적용된다: nullable 로 더하고 → 있는 행을 채우고 → NOT NULL 과 CHECK 를 건다.
-- 있는 행은 updated_at = created_at, created_by = updated_by = nil UUID 다. nil UUID 는 "행위자를 모른다"는 뜻이고 앱은 넣지 않는다.

ALTER TABLE category
    ADD COLUMN created_by VARCHAR(36),
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD COLUMN updated_by VARCHAR(36);

UPDATE category
SET created_by = '00000000-0000-0000-0000-000000000000',
    updated_at = created_at,
    updated_by = '00000000-0000-0000-0000-000000000000';

ALTER TABLE category
    ALTER COLUMN created_by SET NOT NULL,
    ALTER COLUMN updated_at SET NOT NULL,
    ALTER COLUMN updated_by SET NOT NULL,
    ADD CONSTRAINT chk_category_updated_order CHECK (updated_at >= created_at);

ALTER TABLE product
    ADD COLUMN created_by VARCHAR(36),
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD COLUMN updated_by VARCHAR(36);

UPDATE product
SET created_by = '00000000-0000-0000-0000-000000000000',
    updated_at = created_at,
    updated_by = '00000000-0000-0000-0000-000000000000';

ALTER TABLE product
    ALTER COLUMN created_by SET NOT NULL,
    ALTER COLUMN updated_at SET NOT NULL,
    ALTER COLUMN updated_by SET NOT NULL,
    ADD CONSTRAINT chk_product_updated_order CHECK (updated_at >= created_at);
