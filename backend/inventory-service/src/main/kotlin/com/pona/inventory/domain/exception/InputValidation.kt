package com.pona.inventory.domain.exception

fun requireInput(valid: Boolean, message: String) {
    if (!valid) throw BaseException(ErrorCode.INVALID_INPUT, message)
}
