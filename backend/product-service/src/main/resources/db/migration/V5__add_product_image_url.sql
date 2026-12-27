ALTER TABLE products
    ADD COLUMN image_url VARCHAR(2048) NULL COMMENT '상품을 대표하는 이미지 주소. 이미지가 없으면 NULL' AFTER description;
