package com.pona.member.interfaces.web.response

class SingleResponse<T>(
    val data: T,
    successCode: SuccessCode = SuccessCode.OK,
) : BaseResponse(successCode)
