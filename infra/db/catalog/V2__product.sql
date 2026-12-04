-- 상품 (docs/design/F001-core-commerce-loop.md §5.2 · §9).
-- product_id 는 product_id_seq 에서 번호를 받아 'P' 와 네 자리 이상 숫자로 매긴다 (P0001 …).
-- 상태와 공개 시각은 짝이다: DRAFT 면 published_at 이 없고, PUBLISHED 면 있다.

CREATE SEQUENCE product_id_seq AS BIGINT MINVALUE 1 MAXVALUE 999999999 NO CYCLE;

CREATE TABLE product (
    product_id   VARCHAR(10)  NOT NULL,
    name         VARCHAR(100) NOT NULL,
    description  TEXT         NOT NULL,
    price        BIGINT       NOT NULL,
    status       VARCHAR(16)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    published_at TIMESTAMPTZ,
    CONSTRAINT pk_product PRIMARY KEY (product_id),
    CONSTRAINT chk_product_product_id CHECK (product_id ~ '^P[0-9]{4,9}$'),
    CONSTRAINT chk_product_name CHECK (btrim(name) <> ''),
    CONSTRAINT chk_product_price CHECK (price > 0),
    CONSTRAINT chk_product_status CHECK (status IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT chk_product_published_at CHECK ((status = 'PUBLISHED') = (published_at IS NOT NULL)),
    CONSTRAINT chk_product_published_order CHECK (published_at >= created_at)
);

CREATE INDEX idx_product_published ON product (product_id) WHERE status = 'PUBLISHED';
