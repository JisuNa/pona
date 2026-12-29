package com.pona.order.domain.model

import java.time.Instant

data class OrderSummary(
    val id: Long,
    val status: OrderStatus,
    val totalAmount: Long,
    val paymentExpiresAt: Instant,
    val createdAt: Instant,
)
