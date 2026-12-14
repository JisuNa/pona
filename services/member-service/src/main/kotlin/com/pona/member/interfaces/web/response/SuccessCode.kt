package com.pona.member.interfaces.web.response

enum class SuccessCode(
    val code: String,
    val message: String,
) {
    OK("200.1", "ok"),
    CREATED("201.1", "created"),
}
