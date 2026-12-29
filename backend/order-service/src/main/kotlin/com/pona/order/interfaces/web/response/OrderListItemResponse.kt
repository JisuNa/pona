package com.pona.order.interfaces.web.response

import com.pona.order.domain.model.OrderListItem
import com.pona.order.domain.model.OrderStatus
import java.time.Instant

data class OrderListItemResponse(
    val id: Long,
    val status: OrderStatus,
    val totalAmount: Long,
    val paymentExpiresAt: Instant,
    val createdAt: Instant,
    val representativeProductName: String,
    val representativeProductImageUrl: String?,
    val itemCount: Int,
) {
    companion object {
        fun from(order: OrderListItem): OrderListItemResponse = OrderListItemResponse(
            order.summary.id,
            order.summary.status,
            order.summary.totalAmount,
            order.summary.paymentExpiresAt,
            order.summary.createdAt,
            order.representativeProductName,
            order.representativeProductImageUrl,
            order.itemCount,
        )
    }
}
