package com.pona.payment.interfaces.web.response

data class ErrorResponse(
    val code: String,
    val message: String,
    val status: Int,
)
