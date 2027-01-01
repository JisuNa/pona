package com.pona.payment.domain.model

data class PreparedPayment(
    val payment: Payment,
    val orderName: String,
)
