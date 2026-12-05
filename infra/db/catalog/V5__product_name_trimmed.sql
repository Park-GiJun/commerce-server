-- 상품 이름은 앞뒤 공백을 지운 값으로 저장한다 (docs/design/F001-core-commerce-loop.md §5.2).
-- 분류 이름(V4)과 같이 앱이 지운 값만 들어오게 DB 도 지운 값만 받는다. 상품 이름은 사본으로 퍼지므로 공백만 다른 값을 막는다.
-- 지우는 문자는 ASCII 공백류(스페이스 · \t · \n · \r · \f · \v)다. btrim 기본값은 스페이스만 지운다.
-- 앞뒤 공백이 있는 행이 이미 있으면 실패한다. 적용 시점에는 product 행이 없다.

ALTER TABLE product
    ADD CONSTRAINT chk_product_name_trimmed CHECK (name = btrim(name, E' \t\n\r\f\x0B'));
