CREATE TABLE payments
(
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '결제 식별자',
    order_id          BIGINT UNSIGNED NOT NULL COMMENT '주문 식별자',
    member_id         BIGINT UNSIGNED NOT NULL COMMENT '회원 식별자',
    pg_provider       VARCHAR(20) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '결제를 처리하는 PG(TOSS: 토스페이먼츠)',
    pg_order_id       VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'PG에 보내는 주문번호. 결제를 시도할 때마다 새로 만든다. 승인 요청의 멱등키로도 쓴다',
    pg_payment_key    VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT 'PG가 발급한 결제 키(토스페이먼츠는 paymentKey). 승인 요청 전이면 NULL',
    amount            BIGINT UNSIGNED NOT NULL COMMENT '결제 금액(원)',
    status            VARCHAR(20) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '결제 상태(READY: 생성, CONFIRMING: 승인 결과 확인 중, DONE: 승인 완료, FAILED: 승인 실패, NEEDS_REVIEW: 사람이 확인해야 함)',
    failure_code      VARCHAR(100) NULL COMMENT '승인 실패 코드. 실패하지 않았으면 NULL',
    approved_at       DATETIME(6) NULL COMMENT '승인 일시(UTC). 승인 전이면 NULL',
    created_at        DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '생성 일시(UTC)',
    updated_at        DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '수정 일시(UTC)',
    active_order_id   BIGINT UNSIGNED AS (CASE WHEN status IN ('CONFIRMING', 'DONE', 'NEEDS_REVIEW') THEN order_id END) STORED COMMENT '한 주문의 중복 승인을 막는 값. READY, FAILED 면 NULL',
    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT uk_payments_id_pg_provider UNIQUE (id, pg_provider),
    CONSTRAINT uk_payments_pg_order_id UNIQUE (pg_order_id),
    CONSTRAINT uk_payments_pg_payment_key UNIQUE (pg_provider, pg_payment_key),
    CONSTRAINT uk_payments_active_order_id UNIQUE (active_order_id),
    CONSTRAINT ck_payments_confirm_key CHECK (
        (status NOT IN ('CONFIRMING', 'DONE') AND approved_at IS NULL)
        OR (pg_payment_key IS NOT NULL AND pg_payment_key <> '')
    ),
    CONSTRAINT ck_payments_approved_at CHECK (
        (status <> 'DONE' OR approved_at IS NOT NULL)
        AND (status NOT IN ('READY', 'CONFIRMING', 'FAILED') OR approved_at IS NULL)
    ),
    INDEX idx_payments_order_id (order_id),
    INDEX idx_payments_status_updated_at (status, updated_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '결제';

CREATE TABLE ledger_transactions
(
    id                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '원장 거래 식별자',
    payment_id           BIGINT UNSIGNED NOT NULL COMMENT '결제 식별자',
    type                 VARCHAR(20) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '거래 종류(APPROVAL: 승인)',
    pg_provider          VARCHAR(20) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '거래를 처리한 PG. 결제의 PG와 같아야 한다',
    pg_transaction_key   VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'PG가 발급한 거래 키. 한 결제의 승인 거래와 취소 거래를 구분한다',
    transacted_at        DATETIME(6) NOT NULL COMMENT '거래 일시(UTC)',
    CONSTRAINT pk_ledger_transactions PRIMARY KEY (id),
    CONSTRAINT uk_ledger_transactions_pg_transaction_key UNIQUE (pg_provider, pg_transaction_key),
    CONSTRAINT uk_ledger_transactions_payment_type UNIQUE (payment_id, type),
    INDEX idx_ledger_transactions_transacted_at (transacted_at),
    CONSTRAINT fk_ledger_transactions_payment FOREIGN KEY (payment_id, pg_provider) REFERENCES payments (id, pg_provider)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '원장 거래';

CREATE TABLE ledger_entries
(
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '분개 식별자',
    ledger_transaction_id BIGINT UNSIGNED NOT NULL COMMENT '원장 거래 식별자',
    account               VARCHAR(30) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '계정(TOSS_RECEIVABLE: 토스페이먼츠에서 받을 돈, ADVANCE_RECEIVED: 고객에게 미리 받은 상품 대금). PG마다 받을 돈 계정을 따로 둔다',
    direction             VARCHAR(10) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '차변, 대변 구분(DEBIT: 차변, CREDIT: 대변)',
    amount                BIGINT UNSIGNED NOT NULL COMMENT '금액(원)',
    CONSTRAINT pk_ledger_entries PRIMARY KEY (id),
    CONSTRAINT uk_ledger_entries_transaction_account_direction UNIQUE (ledger_transaction_id, account, direction),
    CONSTRAINT fk_ledger_entries_ledger_transaction FOREIGN KEY (ledger_transaction_id) REFERENCES ledger_transactions (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '원장 분개';
