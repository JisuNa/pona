CREATE TABLE members
(
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '회원 ID',
    email         VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL COMMENT '로그인 이메일. 앱에서 trim + 소문자 정규화 후 저장, 대소문자 구분 비교',
    name          VARCHAR(50)  NOT NULL COMMENT '회원 이름. 앞뒤 공백 제거, 1~50자',
    password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 해시',
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '가입 시각(UTC)',
    CONSTRAINT pk_members PRIMARY KEY (id),
    CONSTRAINT uk_members_email UNIQUE (email),
    CONSTRAINT ck_members_email_normalized CHECK (email = LOWER(TRIM(email)) AND email <> ''),
    CONSTRAINT ck_members_name_not_blank CHECK (name = TRIM(name) AND name <> '')
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '회원';
