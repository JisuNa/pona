package com.pona.order.infrastructure.client

import com.pona.order.domain.model.OrderableSku

data class SkuLookupResponse(
    val data: Data,
) {
    data class Data(
        val items: List<OrderableSku>,
    )
}
