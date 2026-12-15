CREATE TABLE products
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '상품 식별자',
    category_id BIGINT UNSIGNED NOT NULL COMMENT '상품이 속한 카테고리 식별자',
    name        VARCHAR(255) NOT NULL COMMENT '상품 이름',
    description TEXT NOT NULL COMMENT '상품 설명',
    status      VARCHAR(20) NOT NULL COMMENT '상품 판매 상태',
    CONSTRAINT pk_products PRIMARY KEY (id),
    INDEX idx_products_status_id (status, id),
    INDEX idx_products_status_category_id (status, category_id, id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '상품';

CREATE TABLE product_options
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '상품 옵션 식별자',
    product_id BIGINT UNSIGNED NOT NULL COMMENT '옵션이 속한 상품 식별자',
    name       VARCHAR(255) NOT NULL COMMENT '상품 옵션 이름',
    price      BIGINT UNSIGNED NOT NULL COMMENT '옵션 가격(원)',
    CONSTRAINT pk_product_options PRIMARY KEY (id),
    CONSTRAINT fk_product_options_product FOREIGN KEY (product_id) REFERENCES products (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '상품 옵션';
