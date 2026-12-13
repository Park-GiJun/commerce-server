-- 회원 (docs/design/F001-core-commerce-loop.md §5.1 · §5 「감사 컬럼」, docs/adr/0016-audit-columns-on-human-edited-tables.md).
-- user_id 는 앱이 만든 UUID 문자열이다. 값의 꼴은 앱의 UserId 가 검증한다.
-- email 은 앱이 앞뒤 공백을 지우고 소문자로 정규화해 넣는다. DB 는 소문자인지와 겹치지 않는지만 지킨다.
-- password_hash 는 해시만 담는다. 평문 비밀번호는 어디에도 적지 않는다.
-- role 은 가입 때 한 번 정한다 (USER · ADMIN).
-- 감사 값은 앱이 넣는다. 기본값 · 트리거를 두지 않는다. 가입은 created_by = updated_by = user_id 다. _by 에 FK 를 두지 않는다.

CREATE TABLE app_user (
    user_id       VARCHAR(36)  NOT NULL,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(16)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    created_by    VARCHAR(36)  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    updated_by    VARCHAR(36)  NOT NULL,
    CONSTRAINT pk_app_user PRIMARY KEY (user_id),
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT chk_app_user_email_lower CHECK (email = lower(email)),
    CONSTRAINT chk_app_user_password_hash CHECK (btrim(password_hash) <> ''),
    CONSTRAINT chk_app_user_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT chk_app_user_updated_order CHECK (updated_at >= created_at)
);
