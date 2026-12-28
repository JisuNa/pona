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
    active_order_id   BIGINT UNSIGNED AS (CASE WHEN status IN ('CONFIRMING', 'DONE', 'NEEDS_REVIEW') THEN order_id END) STORED COMMENT '한 주문의 중복 승인을 막는 값. READY, FAILED 면 NULL',
    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT uk_payments_toss_order_id UNIQUE (toss_order_id),
    CONSTRAINT uk_payments_toss_payment_key UNIQUE (toss_payment_key),
    CONSTRAINT uk_payments_active_order_id UNIQUE (active_order_id),
    INDEX idx_payments_status_order_notified_at (status, order_notified_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '결제';

CREATE TABLE ledger_transactions
(
    id                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '원장 거래 식별자',
    payment_id           BIGINT UNSIGNED NOT NULL COMMENT '결제 식별자',
    type                 VARCHAR(20) NOT NULL COMMENT '거래 종류(APPROVAL: 승인)',
    toss_transaction_key VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '토스페이먼츠 거래 키',
    transacted_at        DATETIME(6) NOT NULL COMMENT '거래 일시(UTC)',
    CONSTRAINT pk_ledger_transactions PRIMARY KEY (id),
    CONSTRAINT uk_ledger_transactions_toss_transaction_key UNIQUE (toss_transaction_key),
    INDEX idx_ledger_transactions_transacted_at (transacted_at),
    CONSTRAINT fk_ledger_transactions_payment FOREIGN KEY (payment_id) REFERENCES payments (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '원장 거래';

CREATE TABLE ledger_entries
(
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '분개 식별자',
    ledger_transaction_id BIGINT UNSIGNED NOT NULL COMMENT '원장 거래 식별자',
    account               VARCHAR(30) NOT NULL COMMENT '계정(TOSS_RECEIVABLE: 토스에서 받을 돈, ADVANCE_RECEIVED: 고객에게 미리 받은 상품 대금)',
    direction             VARCHAR(10) NOT NULL COMMENT '차변, 대변 구분(DEBIT: 차변, CREDIT: 대변)',
    amount                BIGINT UNSIGNED NOT NULL COMMENT '금액(원)',
    CONSTRAINT pk_ledger_entries PRIMARY KEY (id),
    CONSTRAINT uk_ledger_entries_transaction_account_direction UNIQUE (ledger_transaction_id, account, direction),
    CONSTRAINT fk_ledger_entries_ledger_transaction FOREIGN KEY (ledger_transaction_id) REFERENCES ledger_transactions (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '원장 분개';
