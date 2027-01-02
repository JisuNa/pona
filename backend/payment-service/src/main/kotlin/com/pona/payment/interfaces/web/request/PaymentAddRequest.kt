package com.pona.payment.interfaces.web.request

import jakarta.validation.constraints.Min

data class PaymentAddRequest(
    @field:Min(value = 1, message = "orderId 값은 {value} 이상이어야 합니다")
    val orderId: Long,
)
