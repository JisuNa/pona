CREATE TABLE inventory
(
    sku_id   BIGINT UNSIGNED NOT NULL COMMENT 'SKU 식별자',
    quantity INT UNSIGNED NOT NULL COMMENT '현재 재고 수량',
    CONSTRAINT pk_inventory PRIMARY KEY (sku_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'SKU별 재고';

CREATE TABLE inventory_order
(
    order_id BIGINT UNSIGNED NOT NULL COMMENT '주문 식별자',
    status   VARCHAR(20) NOT NULL COMMENT '처리 상태(DEDUCTED: 차감, REJECTED: 재고 부족, RESTORED: 복구, CANCELLED: 차감 전 취소)',
    CONSTRAINT pk_inventory_order PRIMARY KEY (order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '주문별 재고 처리 결과';

CREATE TABLE inventory_change
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '이력 식별자',
    sku_id          BIGINT UNSIGNED NOT NULL COMMENT 'SKU 식별자',
    order_id        BIGINT UNSIGNED NULL COMMENT '주문 식별자. 주문과 무관하면 NULL',
    reason          VARCHAR(20) NOT NULL COMMENT '변경 사유(INITIAL: 초기 등록, DEDUCTION: 주문 차감, RESTORE: 만료 복구, ADMIN_CHANGE: 관리자 조정)',
    quantity_change INT NOT NULL COMMENT '재고 증감량',
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '변경 일시(UTC)',
    CONSTRAINT pk_inventory_change PRIMARY KEY (id),
    CONSTRAINT uk_inventory_change_order_id_reason_sku_id UNIQUE (order_id, reason, sku_id),
    INDEX idx_inventory_change_sku_id (sku_id),
    CONSTRAINT fk_inventory_change_inventory FOREIGN KEY (sku_id) REFERENCES inventory (sku_id),
    CONSTRAINT fk_inventory_change_inventory_order FOREIGN KEY (order_id) REFERENCES inventory_order (order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '재고 변경 이력';

CREATE TABLE sold_out_outbox
(
    id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '알림 식별자. 알림 순서로도 사용',
    sku_id   BIGINT UNSIGNED NOT NULL COMMENT 'SKU 식별자',
    sold_out TINYINT UNSIGNED NOT NULL COMMENT '품절 여부(1: 품절, 0: 재고 있음)',
    CONSTRAINT pk_sold_out_outbox PRIMARY KEY (id),
    INDEX idx_sold_out_outbox_sku_id (sku_id),
    CONSTRAINT fk_sold_out_outbox_inventory FOREIGN KEY (sku_id) REFERENCES inventory (sku_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '전송 대기 중인 품절 알림';
