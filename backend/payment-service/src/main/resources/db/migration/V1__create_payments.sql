CREATE TABLE payments
(
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '결제 식별자',
    order_id          BIGINT UNSIGNED NOT NULL COMMENT '결제할 주문 식별자(order 서비스의 주문)',
    member_id         BIGINT UNSIGNED NOT NULL COMMENT '결제하는 회원 식별자. 본인의 결제인지 확인할 때 쓴다',
    toss_order_id     VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '토스페이먼츠에 주문번호(orderId)로 보내는 값. 결제를 만들 때마다 무작위로 새로 만들고, 승인 요청의 멱등키로도 쓴다',
    toss_payment_key  VARCHAR(200) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '토스페이먼츠가 발급한 결제 키(paymentKey). 결제 조회에 쓴다. 승인 절차를 시작하기 전이면 NULL',
    amount            BIGINT UNSIGNED NOT NULL COMMENT '결제 금액(원). 결제를 만들 때 주문에서 받아 저장하고, 승인 요청 금액과 비교한다',
    status            VARCHAR(20) NOT NULL COMMENT '결제 상태(READY: 결제 생성, CONFIRMING: 승인 요청을 준비한 때부터 결과를 확인하기 전까지, DONE: 승인 완료, FAILED: 승인 실패, NEEDS_REVIEW: 자동으로 결론을 낼 수 없어 사람이 확인해야 함)',
    failure_code      VARCHAR(100) NULL COMMENT '승인이 실패한 이유. 토스페이먼츠 에러 코드이거나, 조회로 실패를 확인했으면 토스 결제 상태(ABORTED, EXPIRED). 실패하지 않았으면 NULL',
    approved_at       DATETIME(6) NULL COMMENT '승인 일시(UTC). 승인되지 않았으면 NULL',
    order_notified_at DATETIME(6) NULL COMMENT '주문에 결제 완료를 알리고 order 서비스의 확인 응답을 받은 일시(UTC). 아직 확인받지 못했으면 NULL',
    retry_count       INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '지금 예정된 자동 처리(토스 승인 결과 재확인 또는 주문 통지)를 시도한 횟수. 다음 간격과 상한을 정하는 데 쓴다',
    next_retry_at     DATETIME(6) NULL COMMENT '다음 자동 처리(토스 승인 결과 재확인 또는 주문 통지)를 시작할 일시(UTC). 처리하는 동안에는 다른 처리가 끼어들지 못하게 뒤로 미뤄 둔다. 예정된 자동 처리가 없으면 NULL',
    active_order_id   BIGINT UNSIGNED AS (CASE WHEN status IN ('CONFIRMING', 'DONE', 'NEEDS_REVIEW') THEN order_id END) STORED COMMENT '한 주문에 승인 절차를 시작한 결제가 하나만 있게 하는 값. 그런 결제면 주문 식별자, 승인 절차를 시작하기 전이거나 승인에 실패한 결제면 NULL',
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
