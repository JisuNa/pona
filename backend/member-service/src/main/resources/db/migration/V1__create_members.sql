CREATE TABLE members
(
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '회원 식별자',
    email         VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL COMMENT '로그인에 사용하는 이메일 주소(소문자로 저장)',
    name          VARCHAR(50)  NOT NULL COMMENT '회원 이름',
    password_hash VARCHAR(100) NOT NULL COMMENT '비밀번호 해시',
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '가입 일시(UTC)',
    CONSTRAINT pk_members PRIMARY KEY (id),
    CONSTRAINT uk_members_email UNIQUE (email)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '회원';
