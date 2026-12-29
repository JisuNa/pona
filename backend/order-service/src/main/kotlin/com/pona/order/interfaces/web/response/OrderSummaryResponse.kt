package com.pona.order.interfaces.web.response

import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import java.time.Instant

data class OrderSummaryResponse(
    val id: Long,
    val status: OrderStatus,
    val totalAmount: Long,
    val paymentExpiresAt: Instant,
    val createdAt: Instant,
) {
    companion object {
        fun from(order: OrderSummary): OrderSummaryResponse = OrderSummaryResponse(
            order.id,
            order.status,
            order.totalAmount,
            order.paymentExpiresAt,
            order.createdAt,
        )
    }
}
