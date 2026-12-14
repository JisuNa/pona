CREATE TABLE members
(
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    -- 정규화(trim, lowercase)한 값을 바이트 그대로 비교해 Kotlin 의 String 동등성과 일치시킨다.
    email         VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,
    name          VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    CONSTRAINT pk_members PRIMARY KEY (id),
    CONSTRAINT uk_members_email UNIQUE (email)
);
