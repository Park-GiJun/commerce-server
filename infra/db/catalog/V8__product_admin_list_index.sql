-- 관리자의 상품 목록 인덱스 (docs/design/F001-core-commerce-loop.md §5.2 「관리자의 상품 목록」).
-- 관리자 목록은 DRAFT 를 포함한 모든 상품을 created_at 내림차순(동률이면 product_id 내림차순) keyset 으로 읽는다.
-- 공개 목록의 인덱스 둘(V6)은 status = 'PUBLISHED' 부분 인덱스라 쓰지 못한다. 이 인덱스는 부분 인덱스가 아니다.
-- status 로 좁힌 목록도 같은 인덱스를 순서대로 읽으며 거른다.

CREATE INDEX idx_product_created_latest ON product (created_at DESC, product_id DESC);
