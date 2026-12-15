package com.pona.product.interfaces.web.response

class SingleResponse<T>(
    val data: T,
    successCode: SuccessCode = SuccessCode.OK,
) : BaseResponse(successCode)
