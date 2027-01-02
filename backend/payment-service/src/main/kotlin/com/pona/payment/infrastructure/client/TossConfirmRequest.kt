package com.pona.payment.infrastructure.client

data class TossConfirmRequest(
    val paymentKey: String,
    val orderId: String,
    val amount: Long,
)
