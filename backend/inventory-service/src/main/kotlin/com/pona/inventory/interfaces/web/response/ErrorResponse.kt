package com.pona.inventory.interfaces.web.response

data class ErrorResponse(
    val code: String,
    val message: String,
    val status: Int,
)
