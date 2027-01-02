package com.pona.payment.interfaces.web.request

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class PaymentConfirmRequest(
    @field:NotBlank(message = "paymentKey 값은 비어 있을 수 없습니다")
    @field:Size(max = 200, message = "paymentKey 값은 {max}자 이하여야 합니다")
    val paymentKey: String,
    @field:Min(value = 1, message = "amount 값은 {value} 이상이어야 합니다")
    val amount: Long,
)
