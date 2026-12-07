-- 대표 이미지와 상품 찾기 인덱스 (docs/design/F001-core-commerce-loop.md §5.2 「상품 찾기」).
-- image_url 은 NULL 이거나 1~2,048자다. 값의 꼴(절대 URL · / 로 시작하는 경로)은 앱의 ImageUrl 이 검증한다.
-- 공개 목록의 정렬 셋을 keyset 으로 읽는 부분 인덱스 둘:
--   LATEST                  (published_at DESC, product_id DESC)
--   PRICE_ASC · PRICE_DESC  (price, product_id). PRICE_DESC 는 price DESC, product_id ASC 라 정렬 한 단계가 남는다.
-- nullable 컬럼을 더하므로 product 행이 있어도 적용된다.

ALTER TABLE product
    ADD COLUMN image_url VARCHAR(2048),
    ADD CONSTRAINT chk_product_image_url CHECK (image_url IS NULL OR image_url <> '');

CREATE INDEX idx_product_published_latest ON product (published_at DESC, product_id DESC) WHERE status = 'PUBLISHED';
CREATE INDEX idx_product_published_price ON product (price, product_id) WHERE status = 'PUBLISHED';
