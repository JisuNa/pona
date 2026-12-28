CREATE TABLE payments
(
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '결제 식별자',
    order_id          BIGINT UNSIGNED NOT NULL COMMENT '주문 식별자',
    member_id         BIGINT UNSIGNED NOT NULL COMMENT '회원 식별자',
    toss_order_id     VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '토스페이먼츠에 보내는 주문번호. 승인 요청의 멱등키로도 쓴다',
    toss_payment_key  VARCHAR(200) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '토스페이먼츠 결제 키. 승인 요청 전이면 NULL',
    amount            BIGINT UNSIGNED NOT NULL COMMENT '결제 금액(원)',
    status            VARCHAR(20) NOT NULL COMMENT '결제 상태(READY: 생성, CONFIRMING: 승인 결과 확인 중, DONE: 승인 완료, FAILED: 승인 실패, NEEDS_REVIEW: 사람이 확인해야 함)',
    failure_code      VARCHAR(100) NULL COMMENT '승인 실패 코드. 실패하지 않았으면 NULL',
    approved_at       DATETIME(6) NULL COMMENT '승인 일시(UTC). 승인 전이면 NULL',
    order_notified_at DATETIME(6) NULL COMMENT '주문이 결제 완료 통지를 확인한 일시(UTC). 확인 전이면 NULL',
    retry_count       INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '자동 처리(승인 결과 재확인, 주문 통지) 시도 횟수',
    next_retry_at     DATETIME(6) NULL COMMENT '다음 자동 처리 일시(UTC). 예정이 없으면 NULL',
    active_order_id   BIGINT UNSIGNED AS (CASE WHEN status IN ('CONFIRMING', 'DONE', 'NEEDS_REVIEW') THEN order_id END) STORED COMMENT '한 주문의 중복 승인을 막는 값. READY, FAILED 면 NULL',
    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT uk_payments_toss_order_id UNIQUE (toss_order_id),
    CONSTRAINT uk_payments_toss_payment_key UNIQUE (toss_payment_key),
    CONSTRAINT uk_payments_active_order_id UNIQUE (active_order_id),
    INDEX idx_payments_next_retry_at (next_retry_at),
    INDEX idx_payments_approved_at (approved_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '결제';
