package com.pona.product.interfaces.web.response.common

data class ErrorResponse(
    val code: String,
    val message: String,
    val status: Int,
)
