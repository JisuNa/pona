package com.pona.inventory.domain.exception

class BaseException(
    val errorCode: ErrorCode,
    override val message: String = errorCode.message,
) : RuntimeException(message)
