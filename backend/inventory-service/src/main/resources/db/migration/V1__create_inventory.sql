CREATE TABLE inventory
(
    sku_id   BIGINT UNSIGNED NOT NULL COMMENT 'SKU 식별자',
    quantity INT UNSIGNED NOT NULL COMMENT '현재 주문할 수 있는 수량',
    CONSTRAINT pk_inventory PRIMARY KEY (sku_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'SKU별 재고';

CREATE TABLE inventory_order
(
    order_id BIGINT UNSIGNED NOT NULL COMMENT '주문 식별자',
    status   VARCHAR(20) NOT NULL COMMENT '재고 처리 상태(DEDUCTED: 차감 완료, REJECTED: 재고 부족으로 거절, RESTORED: 차감한 수량 복구 완료, CANCELLED: 복구 요청이 먼저 와서 차감하지 않음)',
    CONSTRAINT pk_inventory_order PRIMARY KEY (order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '주문별 재고 처리 결과';

CREATE TABLE inventory_change
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '재고 변경 이력 식별자',
    sku_id          BIGINT UNSIGNED NOT NULL COMMENT '재고가 바뀐 SKU 식별자',
    order_id        BIGINT UNSIGNED NULL COMMENT '주문 식별자. 초기 등록이나 관리자 조정이면 NULL',
    reason          VARCHAR(20) NOT NULL COMMENT '변경 사유(INITIAL: 초기 등록, DEDUCTION: 주문 차감, RESTORE: 주문 만료로 복구, ADJUSTMENT: 관리자 조정)',
    quantity_change INT NOT NULL COMMENT '늘거나 줄어든 수량(예: 5개 입고면 5, 2개 주문이면 -2). 초기 재고가 0개면 0',
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '재고 변경 일시(UTC)',
    CONSTRAINT pk_inventory_change PRIMARY KEY (id),
    CONSTRAINT uk_inventory_change_order_id_reason_sku_id UNIQUE (order_id, reason, sku_id),
    INDEX idx_inventory_change_sku_id (sku_id),
    CONSTRAINT fk_inventory_change_inventory FOREIGN KEY (sku_id) REFERENCES inventory (sku_id),
    CONSTRAINT fk_inventory_change_inventory_order FOREIGN KEY (order_id) REFERENCES inventory_order (order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'SKU별 재고 변경 이력';

CREATE TABLE sold_out_outbox
(
    id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '품절 알림 순서 번호(version). 상품 서비스가 같은 SKU의 오래된 알림과 중복 알림을 거르는 데 쓴다',
    sku_id   BIGINT UNSIGNED NOT NULL COMMENT '품절 여부를 알릴 SKU 식별자. 이 SKU의 재고 행을 잠근 뒤에 알림을 추가한다',
    sold_out TINYINT UNSIGNED NOT NULL COMMENT '재고 변경 직후의 품절 여부(1: 품절, 0: 재고 있음)',
    CONSTRAINT pk_sold_out_outbox PRIMARY KEY (id),
    INDEX idx_sold_out_outbox_sku_id (sku_id),
    CONSTRAINT fk_sold_out_outbox_inventory FOREIGN KEY (sku_id) REFERENCES inventory (sku_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '상품 서비스에 보낼 품절 알림. 재고를 처음 등록하거나 품절 여부가 바뀔 때 추가한다';
