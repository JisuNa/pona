package com.pona.order.domain.model

import java.time.Instant

data class OrderSummary(
    val id: Long,
    val status: OrderStatus,
    val totalAmount: Long,
    val paymentExpiresAt: Instant,
    val createdAt: Instant,
) {
    fun asOf(now: Instant): OrderSummary {
        val expired = status == OrderStatus.RESTORE_PENDING ||
            status == OrderStatus.PENDING_PAYMENT && now >= paymentExpiresAt
        return if (expired) copy(status = OrderStatus.EXPIRED) else this
    }
}
