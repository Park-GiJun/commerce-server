-- 분류 이름은 앞뒤 공백을 지운 값으로 저장한다 (docs/design/F001-core-commerce-loop.md §5.2 「분류 이름의 유일성」).
-- 앱만 지우면 공백만 다른 형제 이름('의류' · ' 의류')을 부분 UNIQUE 인덱스가 막지 못하므로 DB 도 지운 값만 받는다.
-- 지우는 문자는 ASCII 공백류(스페이스 · \t · \n · \r · \f · \v)다. btrim 기본값은 스페이스만 지운다.
-- 앞뒤 공백이 있는 행이 이미 있으면 실패한다. 적용 시점에는 category 행이 없다 (V3 와 같은 단계 1b).

ALTER TABLE category
    ADD CONSTRAINT chk_category_name_trimmed CHECK (name = btrim(name, E' \t\n\r\f\x0B'));
