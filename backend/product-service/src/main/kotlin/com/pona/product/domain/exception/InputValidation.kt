package com.pona.product.domain.exception

fun requireInput(valid: Boolean, message: String) {
    if (!valid) throw BaseException(ErrorCode.INVALID_INPUT, message)
}

fun requireLength(value: String, max: Int, label: String) {
    requireInput(
        value.isNotBlank() && value.codePointCount(0, value.length) <= max,
        "$label 값은 공백이 아닌 1~${max}자여야 합니다",
    )
}
