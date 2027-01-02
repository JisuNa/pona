package com.pona.payment.interfaces.web.request

data class PaymentConfirmRequest(
    val paymentKey: String,
    val amount: Long,
)
