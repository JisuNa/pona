package com.pona.order.domain.model

data class OrderListItem(
    val summary: OrderSummary,
    val representativeProductName: String,
    val representativeProductImageUrl: String?,
    val itemCount: Int,
)
