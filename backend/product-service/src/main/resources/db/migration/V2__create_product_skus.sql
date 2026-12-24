ALTER TABLE products
    ADD COLUMN version BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '관리자가 상품, 옵션, SKU, 재고를 수정할 때마다 1씩 늘어나는 번호. 오래된 화면에서 저장하는 것을 막는다';

CREATE TABLE product_option_groups
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '옵션 종류 식별자',
    product_id BIGINT UNSIGNED NOT NULL COMMENT '옵션 종류가 속한 상품 식별자',
    name       VARCHAR(50) NOT NULL COMMENT '옵션 종류 이름(예: 색상, 향, 사이즈)',
    CONSTRAINT pk_product_option_groups PRIMARY KEY (id),
    CONSTRAINT uk_product_option_groups_product_id_name UNIQUE (product_id, name),
    CONSTRAINT fk_product_option_groups_product FOREIGN KEY (product_id) REFERENCES products (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '상품 옵션 종류';

CREATE TABLE product_option_values
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '옵션값 식별자',
    option_group_id BIGINT UNSIGNED NOT NULL COMMENT '옵션값이 속한 옵션 종류 식별자',
    name            VARCHAR(255) NOT NULL COMMENT '옵션값 이름(예: 01호, 50ml)',
    image_url       VARCHAR(2048) NULL COMMENT '옵션값을 보여주는 이미지 주소. 이미지가 없으면 NULL',
    color_code      VARCHAR(7) NULL COMMENT '색상칩에 칠할 색(예: #D9476A). 색상칩이 없으면 NULL',
    sort_order      INT UNSIGNED NOT NULL COMMENT '같은 옵션 종류 안에서 보여주는 순서. 작을수록 먼저 보인다',
    CONSTRAINT pk_product_option_values PRIMARY KEY (id),
    CONSTRAINT uk_product_option_values_option_group_id_id UNIQUE (option_group_id, id),
    CONSTRAINT uk_product_option_values_option_group_id_name UNIQUE (option_group_id, name),
    CONSTRAINT fk_product_option_values_option_group FOREIGN KEY (option_group_id) REFERENCES product_option_groups (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '상품 옵션값';

CREATE TABLE product_skus
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'SKU 식별자',
    product_id BIGINT UNSIGNED NOT NULL COMMENT 'SKU가 속한 상품 식별자',
    sku_code   VARCHAR(50) NOT NULL COMMENT '주문 단위를 구분하는 고유 코드(대문자로 저장)',
    price      BIGINT UNSIGNED NOT NULL COMMENT '판매가(원)',
    status     VARCHAR(20) NOT NULL COMMENT '판매 상태(ON_SALE: 판매 중, STOPPED: 판매 중지). 품절은 재고 0으로 판단한다',
    stock      INT UNSIGNED NOT NULL COMMENT '남은 재고 수량',
    option_key VARCHAR(104) NOT NULL COMMENT '같은 옵션 조합이 두 번 등록되는 것을 막는 값. 옵션값 식별자를 작은 순서로 -로 이어 만들고, 옵션이 없으면 빈 문자열',
    CONSTRAINT pk_product_skus PRIMARY KEY (id),
    CONSTRAINT uk_product_skus_sku_code UNIQUE (sku_code),
    CONSTRAINT uk_product_skus_product_id_option_key UNIQUE (product_id, option_key),
    CONSTRAINT fk_product_skus_product FOREIGN KEY (product_id) REFERENCES products (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '상품의 주문 가능한 단위(SKU)';

CREATE TABLE product_sku_option_values
(
    sku_id          BIGINT UNSIGNED NOT NULL COMMENT 'SKU 식별자',
    option_group_id BIGINT UNSIGNED NOT NULL COMMENT '옵션 종류 식별자',
    option_value_id BIGINT UNSIGNED NOT NULL COMMENT 'SKU가 고른 옵션값 식별자',
    CONSTRAINT pk_product_sku_option_values PRIMARY KEY (sku_id, option_group_id),
    INDEX idx_product_sku_option_values_group_id_value_id (option_group_id, option_value_id),
    CONSTRAINT fk_product_sku_option_values_sku FOREIGN KEY (sku_id) REFERENCES product_skus (id),
    CONSTRAINT fk_product_sku_option_values_option_value FOREIGN KEY (option_group_id, option_value_id) REFERENCES product_option_values (option_group_id, id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'SKU가 고른 옵션값';
