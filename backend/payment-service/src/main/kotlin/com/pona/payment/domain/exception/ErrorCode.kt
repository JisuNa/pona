package com.pona.payment.domain.exception

enum class ErrorCode(
    val message: String,
) {
    INVALID_INPUT("입력값이 올바르지 않습니다"),
    ORDER_NOT_FOUND("주문을 찾을 수 없습니다"),
    ORDER_NOT_PAYABLE("결제할 수 없는 주문입니다"),
    ORDER_UNAVAILABLE("주문 정보를 확인할 수 없습니다. 잠시 후 다시 시도해 주세요"),
}
