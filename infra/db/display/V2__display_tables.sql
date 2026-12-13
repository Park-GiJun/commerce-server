-- 전시의 표 일곱 (docs/design/F002-display-main.md §5.1).
-- promotion · exhibition · exhibition_product 는 display 의 정본이다. 행을 지우지 않고 내용을 고치지 않는다. 바뀌는 것은 상태와 그 시각뿐이다.
-- product_copy · sales_bucket · member_purchase 는 다른 서비스의 이벤트로 만든 사본 · 집계다. product_copy_backfill 은 사본 채우기의 진행 자리다 (§5.5).
-- ID 는 앱이 만든 UUID 문자열이다. _by 는 행위자의 회원 ID 이고 회원은 commerce_user 에 있어 FK 를 두지 않는다 (ADR-0016).
-- 상태와 시각의 짝: DRAFT 는 published_at · ended_at 이 없고, PUBLISHED 는 published_at 이 있고 ended_at 이 없고, ENDED 는 ended_at 이 있다 (초안을 버리면 published_at 이 없다).
-- 주소(image_url · link_url)의 꼴은 앱의 ImageUrl · LinkUrl 이 검증한다. DB 는 빈 값만 막는다.

CREATE TABLE promotion (
    promotion_id  VARCHAR(36)   NOT NULL,
    placement     VARCHAR(16)   NOT NULL,
    title         VARCHAR(60)   NOT NULL,
    image_url     VARCHAR(2048),
    link_url      VARCHAR(2048),
    starts_at     TIMESTAMPTZ   NOT NULL,
    ends_at       TIMESTAMPTZ   NOT NULL,
    display_order SMALLINT      NOT NULL,
    status        VARCHAR(16)   NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL,
    created_by    VARCHAR(36)   NOT NULL,
    updated_at    TIMESTAMPTZ   NOT NULL,
    updated_by    VARCHAR(36)   NOT NULL,
    published_at  TIMESTAMPTZ,
    ended_at      TIMESTAMPTZ,
    CONSTRAINT pk_promotion PRIMARY KEY (promotion_id),
    CONSTRAINT chk_promotion_promotion_id CHECK (promotion_id ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),
    CONSTRAINT chk_promotion_placement CHECK (placement IN ('STRIP', 'BANNER')),
    CONSTRAINT chk_promotion_title CHECK (title <> '' AND title = btrim(title, E' \t\n\r\f\x0B')),
    CONSTRAINT chk_promotion_image_url CHECK (image_url IS NULL OR image_url <> ''),
    CONSTRAINT chk_promotion_banner_image CHECK (placement <> 'BANNER' OR image_url IS NOT NULL),
    CONSTRAINT chk_promotion_link_url CHECK (link_url IS NULL OR link_url <> ''),
    CONSTRAINT chk_promotion_period CHECK (starts_at < ends_at),
    CONSTRAINT chk_promotion_display_order CHECK (display_order BETWEEN 0 AND 999),
    CONSTRAINT chk_promotion_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ENDED')),
    CONSTRAINT chk_promotion_status_times CHECK (
        (status = 'DRAFT' AND published_at IS NULL AND ended_at IS NULL)
        OR (status = 'PUBLISHED' AND published_at IS NOT NULL AND ended_at IS NULL)
        OR (status = 'ENDED' AND ended_at IS NOT NULL)
    ),
    CONSTRAINT chk_promotion_updated_order CHECK (updated_at >= created_at)
);

CREATE INDEX idx_promotion_visible ON promotion (status, placement, display_order, starts_at DESC);
CREATE INDEX idx_promotion_created ON promotion (created_at DESC, promotion_id DESC);

CREATE TABLE exhibition (
    exhibition_id VARCHAR(36)  NOT NULL,
    title         VARCHAR(60)  NOT NULL,
    description   VARCHAR(500) NOT NULL,
    starts_at     TIMESTAMPTZ  NOT NULL,
    ends_at       TIMESTAMPTZ  NOT NULL,
    display_order SMALLINT     NOT NULL,
    status        VARCHAR(16)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    created_by    VARCHAR(36)  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    updated_by    VARCHAR(36)  NOT NULL,
    published_at  TIMESTAMPTZ,
    ended_at      TIMESTAMPTZ,
    CONSTRAINT pk_exhibition PRIMARY KEY (exhibition_id),
    CONSTRAINT chk_exhibition_exhibition_id CHECK (exhibition_id ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),
    CONSTRAINT chk_exhibition_title CHECK (title <> '' AND title = btrim(title, E' \t\n\r\f\x0B')),
    CONSTRAINT chk_exhibition_description CHECK (description = btrim(description, E' \t\n\r\f\x0B')),
    CONSTRAINT chk_exhibition_period CHECK (starts_at < ends_at),
    CONSTRAINT chk_exhibition_display_order CHECK (display_order BETWEEN 0 AND 999),
    CONSTRAINT chk_exhibition_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ENDED')),
    CONSTRAINT chk_exhibition_status_times CHECK (
        (status = 'DRAFT' AND published_at IS NULL AND ended_at IS NULL)
        OR (status = 'PUBLISHED' AND published_at IS NOT NULL AND ended_at IS NULL)
        OR (status = 'ENDED' AND ended_at IS NOT NULL)
    ),
    CONSTRAINT chk_exhibition_updated_order CHECK (updated_at >= created_at)
);

CREATE INDEX idx_exhibition_visible ON exhibition (status, display_order, starts_at DESC);
CREATE INDEX idx_exhibition_created ON exhibition (created_at DESC, exhibition_id DESC);

-- product_id 에는 product_copy 로의 FK 를 두지 않는다. 사본은 다시 만들 수 있는 값이라 정본 표가 기대지 않는다 (F002 §5.1).
CREATE TABLE exhibition_product (
    exhibition_id VARCHAR(36) NOT NULL,
    position      SMALLINT    NOT NULL,
    product_id    VARCHAR(10) NOT NULL,
    CONSTRAINT pk_exhibition_product PRIMARY KEY (exhibition_id, position),
    CONSTRAINT uq_exhibition_product_product UNIQUE (exhibition_id, product_id),
    CONSTRAINT fk_exhibition_product_exhibition FOREIGN KEY (exhibition_id) REFERENCES exhibition (exhibition_id),
    CONSTRAINT chk_exhibition_product_position CHECK (position BETWEEN 1 AND 20),
    CONSTRAINT chk_exhibition_product_product_id CHECK (product_id ~ '^P[0-9]{4,9}$')
);

CREATE TABLE product_copy (
    product_id   VARCHAR(10)   NOT NULL,
    category_id  VARCHAR(10),
    name         VARCHAR(100)  NOT NULL,
    price        BIGINT        NOT NULL,
    image_url    VARCHAR(2048),
    published_at TIMESTAMPTZ   NOT NULL,
    CONSTRAINT pk_product_copy PRIMARY KEY (product_id),
    CONSTRAINT chk_product_copy_product_id CHECK (product_id ~ '^P[0-9]{4,9}$'),
    CONSTRAINT chk_product_copy_category_id CHECK (category_id IS NULL OR category_id ~ '^C[0-9]{4,9}$'),
    CONSTRAINT chk_product_copy_name CHECK (btrim(name) <> ''),
    CONSTRAINT chk_product_copy_price CHECK (price > 0),
    CONSTRAINT chk_product_copy_image_url CHECK (image_url IS NULL OR image_url <> '')
);

CREATE INDEX idx_product_copy_category ON product_copy (category_id);

CREATE TABLE product_copy_backfill (
    source       VARCHAR(32) NOT NULL,
    next_cursor  TEXT,
    started_at   TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    CONSTRAINT pk_product_copy_backfill PRIMARY KEY (source),
    CONSTRAINT chk_product_copy_backfill_source CHECK (source IN ('CATALOG_PRODUCT')),
    CONSTRAINT chk_product_copy_backfill_cursor CHECK (next_cursor IS NULL OR next_cursor <> ''),
    CONSTRAINT chk_product_copy_backfill_order CHECK (completed_at IS NULL OR completed_at >= started_at)
);

-- bucket_start 는 그 단위로 내림한 UTC 시각이다 (F002 §5.3).
CREATE TABLE sales_bucket (
    granularity  VARCHAR(8)  NOT NULL,
    product_id   VARCHAR(10) NOT NULL,
    bucket_start TIMESTAMPTZ NOT NULL,
    quantity     BIGINT      NOT NULL,
    CONSTRAINT pk_sales_bucket PRIMARY KEY (granularity, product_id, bucket_start),
    CONSTRAINT chk_sales_bucket_granularity CHECK (granularity IN ('MINUTE', 'HOUR')),
    CONSTRAINT chk_sales_bucket_product_id CHECK (product_id ~ '^P[0-9]{4,9}$'),
    CONSTRAINT chk_sales_bucket_quantity CHECK (quantity > 0),
    CONSTRAINT chk_sales_bucket_start CHECK (
        (granularity = 'MINUTE' AND bucket_start = date_trunc('minute', bucket_start AT TIME ZONE 'UTC') AT TIME ZONE 'UTC')
        OR (granularity = 'HOUR' AND bucket_start = date_trunc('hour', bucket_start AT TIME ZONE 'UTC') AT TIME ZONE 'UTC')
    )
);

CREATE INDEX idx_sales_bucket_window ON sales_bucket (granularity, bucket_start);

CREATE TABLE member_purchase (
    user_id       VARCHAR(36) NOT NULL,
    product_id    VARCHAR(10) NOT NULL,
    quantity      BIGINT      NOT NULL,
    first_paid_at TIMESTAMPTZ NOT NULL,
    last_paid_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_member_purchase PRIMARY KEY (user_id, product_id),
    CONSTRAINT chk_member_purchase_product_id CHECK (product_id ~ '^P[0-9]{4,9}$'),
    CONSTRAINT chk_member_purchase_quantity CHECK (quantity > 0),
    CONSTRAINT chk_member_purchase_paid_order CHECK (first_paid_at <= last_paid_at)
);

CREATE INDEX idx_member_purchase_recent ON member_purchase (user_id, last_paid_at DESC);
