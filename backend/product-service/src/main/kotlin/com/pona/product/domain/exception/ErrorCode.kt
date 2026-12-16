package com.pona.product.domain.exception

enum class ErrorCode(
    val message: String,
) {
    INVALID_INPUT("입력값이 올바르지 않습니다"),
    PRODUCT_NOT_FOUND("상품을 찾을 수 없습니다"),
}
