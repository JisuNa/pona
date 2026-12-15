package com.pona.member.domain.exception

internal inline fun requireInput(valid: Boolean, message: () -> String) {
    if (!valid) throw BaseException(ErrorCode.INVALID_INPUT, message())
}
