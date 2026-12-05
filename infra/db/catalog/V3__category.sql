-- 분류 (docs/design/F001-core-commerce-loop.md §5.2 · §9).
-- category_id 는 category_id_seq 에서 번호를 받아 'C' 와 네 자리 이상 숫자로 매긴다 (C0001 …).
-- 대분류 1 · 중분류 2 · 소분류 3. 상위 분류의 깊이를 parent_depth 로 자기 행에 적고,
-- 복합 FK (parent_id, parent_depth) → (category_id, depth) 로 원본과 맞춘다. 대분류는 두 칸이 NULL 이라 FK 검사를 받지 않는다 (MATCH SIMPLE).
-- 이름은 같은 상위 분류 아래에서 겹치지 않는다. 대분류는 parent_id 가 NULL 이라 부분 UNIQUE 인덱스를 따로 둔다 (NULLS NOT DISTINCT 는 쓰지 않는다).
-- 상태와 비활성 시각은 짝이다: ACTIVE 면 deactivated_at 이 없고, INACTIVE 면 있다.
-- product 는 소분류에만 붙는다: category_depth 는 3 으로 고정이고 복합 FK (category_id, category_depth) → category (category_id, depth).
-- product 에 NOT NULL 컬럼을 기본값 없이 더하므로 product 행이 없을 때만 된다 (docs/plan/M1/00-persistence-tables.md 1b).

CREATE SEQUENCE category_id_seq AS BIGINT MINVALUE 1 MAXVALUE 999999999 NO CYCLE;

CREATE TABLE category (
    category_id    VARCHAR(10) NOT NULL,
    parent_id      VARCHAR(10),
    parent_depth   SMALLINT,
    depth          SMALLINT    NOT NULL,
    name           VARCHAR(50) NOT NULL,
    status         VARCHAR(16) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    deactivated_at TIMESTAMPTZ,
    CONSTRAINT pk_category PRIMARY KEY (category_id),
    CONSTRAINT uq_category_category_id_depth UNIQUE (category_id, depth),
    CONSTRAINT chk_category_category_id CHECK (category_id ~ '^C[0-9]{4,9}$'),
    CONSTRAINT chk_category_depth CHECK (depth BETWEEN 1 AND 3),
    CONSTRAINT chk_category_parent CHECK (
        (depth = 1 AND parent_id IS NULL AND parent_depth IS NULL)
        OR (depth > 1 AND parent_id IS NOT NULL AND parent_depth IS NOT NULL AND parent_depth = depth - 1)
    ),
    CONSTRAINT fk_category_parent FOREIGN KEY (parent_id, parent_depth) REFERENCES category (category_id, depth) MATCH SIMPLE,
    CONSTRAINT chk_category_name CHECK (btrim(name) <> ''),
    CONSTRAINT chk_category_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT chk_category_deactivated_at CHECK ((status = 'INACTIVE') = (deactivated_at IS NOT NULL)),
    CONSTRAINT chk_category_deactivated_order CHECK (deactivated_at >= created_at)
);

CREATE UNIQUE INDEX uq_category_sibling_name ON category (parent_id, name) WHERE parent_id IS NOT NULL;
CREATE UNIQUE INDEX uq_category_root_name ON category (name) WHERE parent_id IS NULL;
CREATE INDEX idx_category_parent ON category (parent_id);

ALTER TABLE product
    ADD COLUMN category_id VARCHAR(10) NOT NULL,
    ADD COLUMN category_depth SMALLINT NOT NULL,
    ADD CONSTRAINT chk_product_category_depth CHECK (category_depth = 3),
    ADD CONSTRAINT fk_product_category FOREIGN KEY (category_id, category_depth) REFERENCES category (category_id, depth);

CREATE INDEX idx_product_category_published ON product (category_id) WHERE status = 'PUBLISHED';
