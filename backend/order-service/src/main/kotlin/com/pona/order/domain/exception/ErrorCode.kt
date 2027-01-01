package com.pona.order.domain.exception

enum class ErrorCode(
    val message: String,
) {
    INVALID_INPUT("입력값이 올바르지 않습니다"),
    ORDER_NOT_FOUND("주문을 찾을 수 없습니다"),
    IDEMPOTENCY_KEY_CONFLICT("같은 요청 키로 내용이 다른 주문을 요청했습니다"),
    SKU_UNAVAILABLE("판매하지 않는 상품이 있습니다"),
    PRICE_CHANGED("상품 가격이 변경되었습니다"),
    PRODUCT_UNAVAILABLE("상품 정보를 확인할 수 없습니다. 잠시 후 다시 시도해 주세요"),
    PAYMENT_START_RETRY("다른 결제가 승인 중입니다. 잠시 후 다시 시도해 주세요"),
    PAYMENT_START_REJECTED("이 결제로 승인할 수 없는 주문입니다"),
    PAYMENT_RESULT_CONFLICT("결제 결과가 주문 상태와 맞지 않습니다"),
}
