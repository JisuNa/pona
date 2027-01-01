package com.pona.order.interfaces.web.request

import com.pona.order.domain.model.PaymentResult

data class PaymentResultRequest(
    val status: PaymentResult,
)
