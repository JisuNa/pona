CREATE TABLE refresh_tokens
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '리프레시 토큰 식별자',
    member_id  BIGINT UNSIGNED NOT NULL COMMENT '토큰을 발급받은 회원',
    token_hash VARBINARY(32)   NOT NULL COMMENT '토큰의 SHA-256 해시(원문은 저장하지 않음)',
    expires_at DATETIME(6)     NOT NULL COMMENT '만료 일시(UTC)',
    created_at DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '발급 일시(UTC)',
    CONSTRAINT pk_refresh_tokens PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_member_id FOREIGN KEY (member_id) REFERENCES members (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '리프레시 토큰. 사용하면 삭제하고 새 토큰을 발급';
