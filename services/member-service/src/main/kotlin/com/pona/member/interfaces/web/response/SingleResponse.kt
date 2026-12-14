package com.pona.member.interfaces.web.response

class SingleResponse<T>(
    val data: T,
    successCode: SuccessCode = SuccessCode.OK,
) {
    val code: String = successCode.code
    val message: String = successCode.message
}
