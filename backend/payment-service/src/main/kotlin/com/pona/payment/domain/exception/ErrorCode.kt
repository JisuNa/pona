package com.pona.payment.domain.exception

enum class ErrorCode(
    val message: String,
) {
    INVALID_INPUT("입력값이 올바르지 않습니다"),
    ORDER_NOT_FOUND("주문을 찾을 수 없습니다"),
    ORDER_NOT_PAYABLE("결제할 수 없는 주문입니다"),
    PAYMENT_NOT_FOUND("결제를 찾을 수 없습니다"),
    PAYMENT_AMOUNT_MISMATCH("결제 금액이 일치하지 않습니다"),
    PAYMENT_KEY_CONFLICT("결제 키가 이미 사용되었거나 저장된 값과 다릅니다"),
    PAYMENT_IN_PROGRESS("같은 주문의 다른 결제가 승인 중이거나 완료되었습니다"),
    ORDER_UNAVAILABLE("주문 정보를 확인할 수 없습니다. 잠시 후 다시 시도해 주세요"),
}
