package com.pona.payment.infrastructure.client

import com.pona.payment.domain.model.PaymentStatus

data class OrderResultRequest(
    val status: PaymentStatus,
)
