-- 메시지 큐 기반 결제 처리: 기존 V1을 보존한다.
ALTER TABLE payments
    ADD COLUMN order_sync_status VARCHAR(20) NOT NULL DEFAULT 'NOT_REQUIRED' COMMENT '주문 반영 상태(NOT_REQUIRED, PENDING, APPLIED, REJECTED)' AFTER order_notified_at,
    ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '생성 일시(UTC)',
    ADD COLUMN updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) COMMENT '수정 일시(UTC)';

UPDATE payments
SET order_sync_status = CASE
    WHEN order_notified_at IS NOT NULL THEN 'APPLIED'
    WHEN status = 'DONE' THEN 'PENDING'
    WHEN status = 'NEEDS_REVIEW' AND approved_at IS NOT NULL THEN 'REJECTED'
    ELSE 'NOT_REQUIRED' END,
    status = CASE WHEN status = 'NEEDS_REVIEW' AND approved_at IS NOT NULL THEN 'DONE' ELSE status END;

ALTER TABLE payments
    ADD CONSTRAINT ck_payments_amount CHECK (amount > 0),
    ADD CONSTRAINT ck_payments_status CHECK (status IN ('READY', 'CONFIRMING', 'DONE', 'FAILED', 'NEEDS_REVIEW')),
    ADD CONSTRAINT ck_payments_confirm_key CHECK (status NOT IN ('CONFIRMING', 'DONE') OR toss_payment_key IS NOT NULL),
    ADD CONSTRAINT ck_payments_approved_at CHECK (status <> 'DONE' OR approved_at IS NOT NULL),
    ADD CONSTRAINT ck_payments_order_sync CHECK (
        (status = 'DONE' AND order_sync_status IN ('PENDING', 'APPLIED', 'REJECTED'))
        OR (status <> 'DONE' AND order_sync_status = 'NOT_REQUIRED')
    ),
    ADD CONSTRAINT ck_payments_order_notified CHECK (
        (order_sync_status = 'APPLIED' AND order_notified_at IS NOT NULL)
        OR (order_sync_status <> 'APPLIED' AND order_notified_at IS NULL)
    ),
    ADD INDEX idx_payments_status_updated_at (status, updated_at),
    ADD INDEX idx_payments_order_sync_updated_at (order_sync_status, updated_at),
    ADD INDEX idx_payments_order_id (order_id);

ALTER TABLE ledger_entries
    ADD CONSTRAINT ck_ledger_entries_amount CHECK (amount > 0),
    ADD CONSTRAINT ck_ledger_entries_direction CHECK (direction IN ('DEBIT', 'CREDIT'));

CREATE TABLE payment_outbox
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '아웃박스 식별자',
    event_id        CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '발행·재전송에 동일하게 쓰는 이벤트 ID',
    payment_id      BIGINT UNSIGNED NOT NULL COMMENT '결제 식별자',
    event_type      VARCHAR(40) NOT NULL COMMENT '메시지 종류',
    payload         JSON NOT NULL COMMENT '버전이 포함된 메시지 본문',
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, PUBLISHING, PUBLISHED, FAILED',
    attempt_count   INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '발행 시도 횟수',
    next_attempt_at DATETIME(6) NOT NULL COMMENT '다음 발행 시각(UTC)',
    lease_token     CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '발행 작업 소유권',
    lease_until     DATETIME(6) NULL COMMENT '발행 작업 임대 만료(UTC)',
    last_error_code VARCHAR(100) NULL COMMENT '마지막 발행 실패 코드',
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '생성 일시(UTC)',
    published_at    DATETIME(6) NULL COMMENT '브로커 발행 확인 시각(UTC)',
    CONSTRAINT pk_payment_outbox PRIMARY KEY (id),
    CONSTRAINT uk_payment_outbox_event_id UNIQUE (event_id),
    CONSTRAINT fk_payment_outbox_payment FOREIGN KEY (payment_id) REFERENCES payments (id),
    CONSTRAINT ck_payment_outbox_status CHECK (status IN ('PENDING', 'PUBLISHING', 'PUBLISHED', 'FAILED')),
    CONSTRAINT ck_payment_outbox_lease CHECK (
        (status = 'PUBLISHING' AND lease_token IS NOT NULL AND lease_until IS NOT NULL)
        OR (status <> 'PUBLISHING' AND lease_token IS NULL AND lease_until IS NULL)
    ),
    CONSTRAINT ck_payment_outbox_published CHECK (
        (status = 'PUBLISHED' AND published_at IS NOT NULL)
        OR (status <> 'PUBLISHED' AND published_at IS NULL)
    ),
    INDEX idx_payment_outbox_due (status, next_attempt_at, id),
    INDEX idx_payment_outbox_lease (status, lease_until, id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '결제 메시지 발행 아웃박스';

CREATE TABLE payment_consumed_events
(
    consumer_name VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '논리 소비자 이름',
    event_id      CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '처리한 메시지 식별자',
    processed_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '처리 완료 일시(UTC)',
    CONSTRAINT pk_payment_consumed_events PRIMARY KEY (consumer_name, event_id),
    INDEX idx_payment_consumed_events_processed_at (processed_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '결제 소비자 멱등성 기록';
