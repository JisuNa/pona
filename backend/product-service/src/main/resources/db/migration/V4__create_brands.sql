CREATE TABLE brands
(
    id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '브랜드 식별자',
    name             VARCHAR(100) NOT NULL COMMENT '브랜드 이름',
    description      TEXT NOT NULL COMMENT '브랜드 소개',
    banner_image_url VARCHAR(2048) NULL COMMENT '브랜드 페이지 상단에 보여주는 배너 이미지 주소. 배너가 없으면 NULL',
    CONSTRAINT pk_brands PRIMARY KEY (id),
    CONSTRAINT uk_brands_name UNIQUE (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '브랜드';

ALTER TABLE products
    ADD COLUMN brand_id BIGINT UNSIGNED NOT NULL COMMENT '상품의 브랜드 식별자' AFTER category_id,
    ADD CONSTRAINT fk_products_brand FOREIGN KEY (brand_id) REFERENCES brands (id);
