CREATE TABLE categories
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '카테고리 식별자',
    parent_id  BIGINT UNSIGNED NULL COMMENT '상위 카테고리 식별자. 최상위 카테고리면 NULL',
    name       VARCHAR(50) NOT NULL COMMENT '카테고리 이름(예: 메이크업, 상의, 쿠션)',
    sort_order INT UNSIGNED NOT NULL COMMENT '같은 상위 카테고리 안에서 보여주는 순서. 작을수록 먼저 보인다',
    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT uk_categories_parent_id_name UNIQUE (parent_id, name),
    UNIQUE INDEX uk_categories_root_name ((CASE WHEN parent_id IS NULL THEN 1 ELSE NULL END), name),
    CONSTRAINT fk_categories_parent FOREIGN KEY (parent_id) REFERENCES categories (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '상품 카테고리';

ALTER TABLE products
    ADD CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id);
