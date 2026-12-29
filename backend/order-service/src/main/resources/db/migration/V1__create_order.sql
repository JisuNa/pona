CREATE TABLE `order`
(
    id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '주문 식별자',
    member_id          BIGINT UNSIGNED NOT NULL COMMENT '회원 식별자',
    idempotency_key    VARCHAR(36) NOT NULL COMMENT '중복 주문을 막는 요청 키(UUID)',
    total_amount       BIGINT UNSIGNED NOT NULL COMMENT '결제 금액(원)',
    status             VARCHAR(20) NOT NULL COMMENT '주문 상태(STOCK_PENDING: 재고 차감 중, STOCK_REJECTED: 재고 부족, PENDING_PAYMENT: 결제 대기, CONFIRMING: 승인 결과 확인 중, PAID: 결제 완료, RESTORE_PENDING: 만료 후 재고 복구 중, EXPIRED: 만료)',
    payment_id         BIGINT UNSIGNED NULL COMMENT '승인 중이거나 승인된 결제 식별자. 없으면 NULL',
    payment_expires_at DATETIME(6) NOT NULL COMMENT '결제 기한(UTC)',
    created_at         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '생성 일시(UTC)',
    updated_at         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '수정 일시(UTC)',
    CONSTRAINT pk_order PRIMARY KEY (id),
    CONSTRAINT uk_order_member_id_idempotency_key UNIQUE (member_id, idempotency_key),
    CONSTRAINT uk_order_payment_id UNIQUE (payment_id),
    INDEX idx_order_status_payment_expires_at (status, payment_expires_at),
    INDEX idx_order_status_updated_at (status, updated_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '주문';

CREATE TABLE order_item
(
    order_id          BIGINT UNSIGNED NOT NULL COMMENT '주문 식별자',
    sku_id            BIGINT UNSIGNED NOT NULL COMMENT 'SKU 식별자',
    sku_code          VARCHAR(50) NOT NULL COMMENT '주문 당시 SKU 코드',
    product_id        BIGINT UNSIGNED NOT NULL COMMENT '상품 식별자',
    product_name      VARCHAR(255) NOT NULL COMMENT '주문 당시 상품 이름',
    product_image_url VARCHAR(2048) NULL COMMENT '주문 당시 상품 이미지 주소. 없으면 NULL',
    brand_id          BIGINT UNSIGNED NOT NULL COMMENT '주문 당시 브랜드 식별자',
    brand_name        VARCHAR(100) NOT NULL COMMENT '주문 당시 브랜드 이름',
    selected_options  JSON NOT NULL COMMENT '주문 당시 선택한 옵션(예: [{"name": "색상", "value": "01호"}]). 없으면 빈 배열',
    unit_price        BIGINT UNSIGNED NOT NULL COMMENT '주문 당시 판매가(원)',
    quantity          INT UNSIGNED NOT NULL COMMENT '주문 수량',
    CONSTRAINT pk_order_item PRIMARY KEY (order_id, sku_id),
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES `order` (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '주문 상품';

CREATE TABLE order_shipping_address
(
    order_id        BIGINT UNSIGNED NOT NULL COMMENT '주문 식별자',
    recipient_name  VARCHAR(50) NOT NULL COMMENT '받는 사람 이름',
    recipient_phone VARCHAR(30) NOT NULL COMMENT '받는 사람 연락처',
    postal_code     VARCHAR(20) NOT NULL COMMENT '우편번호',
    address         VARCHAR(255) NOT NULL COMMENT '기본 주소',
    address_detail  VARCHAR(255) NULL COMMENT '상세 주소. 없으면 NULL',
    CONSTRAINT pk_order_shipping_address PRIMARY KEY (order_id),
    CONSTRAINT fk_order_shipping_address_order FOREIGN KEY (order_id) REFERENCES `order` (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '주문 당시 배송지';
