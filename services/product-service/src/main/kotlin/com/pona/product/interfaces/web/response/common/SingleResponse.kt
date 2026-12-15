package com.pona.product.interfaces.web.response.common

class SingleResponse<T>(
    val data: T,
    successCode: SuccessCode = SuccessCode.OK,
) : BaseResponse(successCode)
