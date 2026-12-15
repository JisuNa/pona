package com.pona.member.interfaces.web.response.common

open class BaseResponse(successCode: SuccessCode) {
    val code: String = successCode.code
    val message: String = successCode.message
}
