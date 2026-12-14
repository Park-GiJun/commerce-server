-- 재고의 표 넷 (docs/design/F001-core-commerce-loop.md §5.3 · §9).
-- stock_item 은 상품 하나의 수량이다. 두 수량은 음수가 되지 않는다 (§9-2). 행은 catalog.product.published.v1 을 받아 (0, 0) 으로 생긴다.
-- reservation 은 주문 하나에 잡은 재고다. RESERVED 에서 COMMITTED · RELEASED 로 끝나고, 끝 상태와 closed_at 은 짝이다 (§9-5).
-- reservation_line 은 예약의 줄이다. 넣기만 한다.
-- stock_event 는 재고 원장이다. 넣기만 한다. seq 는 stock_item 행을 잠근 뒤 max(seq) + 1 로 앱이 매긴다.
-- 원장의 종류마다 델타의 부호가 정해져 있다: RECEIVE (+q, 0), RESERVE (-q, +q), RELEASE (+q, -q), COMMIT (0, -q). 총량을 바꾸는 것은 RECEIVE 와 COMMIT 뿐이다 (§9-1).
-- ref_id 는 RECEIVE 면 입고 요청의 Idempotency-Key, 나머지는 orderId 다. (event_type, ref_id, product_id) UNIQUE 가 재처리를 흡수한다.
-- order_id · user_id 는 다른 서비스가 만든 UUID 문자열이다. 값의 꼴은 앱의 OrderId · UserId 가 검증한다. 주문 · 회원은 다른 DB 에 있어 FK 를 두지 않는다.
-- 시각은 앱이 넣는다. 기본값을 두지 않는다. 감사 컬럼은 두지 않는다 (ADR-0016).

CREATE TABLE stock_item (
    product_id         VARCHAR(10) NOT NULL,
    available_quantity BIGINT      NOT NULL,
    reserved_quantity  BIGINT      NOT NULL,
    CONSTRAINT pk_stock_item PRIMARY KEY (product_id),
    CONSTRAINT chk_stock_item_product_id CHECK (product_id ~ '^P[0-9]{4,9}$'),
    CONSTRAINT chk_stock_item_available_quantity CHECK (available_quantity >= 0),
    CONSTRAINT chk_stock_item_reserved_quantity CHECK (reserved_quantity >= 0)
);

CREATE TABLE reservation (
    order_id    VARCHAR(36) NOT NULL,
    user_id     VARCHAR(36) NOT NULL,
    status      VARCHAR(16) NOT NULL,
    reserved_at TIMESTAMPTZ NOT NULL,
    closed_at   TIMESTAMPTZ,
    CONSTRAINT pk_reservation PRIMARY KEY (order_id),
    CONSTRAINT chk_reservation_status CHECK (status IN ('RESERVED', 'COMMITTED', 'RELEASED')),
    CONSTRAINT chk_reservation_closed_at CHECK ((status IN ('COMMITTED', 'RELEASED')) = (closed_at IS NOT NULL)),
    CONSTRAINT chk_reservation_closed_order CHECK (closed_at >= reserved_at)
);

CREATE TABLE reservation_line (
    order_id   VARCHAR(36) NOT NULL,
    product_id VARCHAR(10) NOT NULL,
    quantity   BIGINT      NOT NULL,
    CONSTRAINT pk_reservation_line PRIMARY KEY (order_id, product_id),
    CONSTRAINT fk_reservation_line_reservation FOREIGN KEY (order_id) REFERENCES reservation (order_id),
    CONSTRAINT fk_reservation_line_stock_item FOREIGN KEY (product_id) REFERENCES stock_item (product_id),
    CONSTRAINT chk_reservation_line_quantity CHECK (quantity > 0)
);

CREATE TABLE stock_event (
    product_id      VARCHAR(10) NOT NULL,
    seq             BIGINT      NOT NULL,
    event_type      VARCHAR(16) NOT NULL,
    available_delta BIGINT      NOT NULL,
    reserved_delta  BIGINT      NOT NULL,
    ref_id          VARCHAR(64) NOT NULL,
    occurred_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_stock_event PRIMARY KEY (product_id, seq),
    CONSTRAINT uq_stock_event_type_ref_product UNIQUE (event_type, ref_id, product_id),
    CONSTRAINT fk_stock_event_stock_item FOREIGN KEY (product_id) REFERENCES stock_item (product_id),
    CONSTRAINT chk_stock_event_seq CHECK (seq > 0),
    CONSTRAINT chk_stock_event_event_type CHECK (event_type IN ('RECEIVE', 'RESERVE', 'RELEASE', 'COMMIT')),
    CONSTRAINT chk_stock_event_ref_id CHECK (btrim(ref_id) <> ''),
    CONSTRAINT chk_stock_event_type_deltas CHECK (
        (event_type = 'RECEIVE' AND available_delta > 0 AND reserved_delta = 0)
        OR (event_type = 'RESERVE' AND available_delta < 0 AND reserved_delta = -available_delta)
        OR (event_type = 'RELEASE' AND available_delta > 0 AND reserved_delta = -available_delta)
        OR (event_type = 'COMMIT' AND available_delta = 0 AND reserved_delta < 0)
        OR event_type NOT IN ('RECEIVE', 'RESERVE', 'RELEASE', 'COMMIT')
    )
);
