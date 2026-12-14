-- 이름과 설명의 길이 상한 (docs/design/F001-core-commerce-loop.md §2 · §3 · §5.2 「DB도 CHECK(char_length)로 같은 상한을 지킨다」).
-- 분류 이름 30자 · 상품 이름 100자 · 상품 설명 1,000자. 앱의 값 타입(CategoryName · ProductName · ProductDescription)과 같은 상한이다.
-- 글자 수는 char_length(코드 포인트)로 센다. octet_length(바이트)가 아니다. 한글 30자는 90바이트다.
-- 하한은 두지 않는다. 이름 1자 이상은 chk_category_name · chk_product_name 이 지키고, 설명은 0자가 된다.
-- product.name 은 VARCHAR(100) 이라 100자를 넘는 값은 CHECK 에 닿기 전에 타입이 막는다. CHECK 는 컬럼을 넓혀도 상한이 남게 둔다.
-- 행이 있어도 적용된다. 상한을 넘는 행이 이미 있으면 실패한다.

ALTER TABLE category
    ADD CONSTRAINT chk_category_name_length CHECK (char_length(name) <= 30);

ALTER TABLE product
    ADD CONSTRAINT chk_product_name_length CHECK (char_length(name) <= 100),
    ADD CONSTRAINT chk_product_description_length CHECK (char_length(description) <= 1000);
