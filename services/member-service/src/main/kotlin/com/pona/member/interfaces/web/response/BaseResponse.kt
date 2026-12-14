package com.pona.member.interfaces.web.response

open class BaseResponse(successCode: SuccessCode) {
    val code: String = successCode.code
    val message: String = successCode.message
}
