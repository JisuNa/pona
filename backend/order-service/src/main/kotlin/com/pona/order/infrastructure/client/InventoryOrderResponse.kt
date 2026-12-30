package com.pona.order.infrastructure.client

import com.pona.order.application.port.out.InventoryResult

data class InventoryOrderResponse(
    val data: Data,
) {
    data class Data(
        val status: InventoryResult,
    )
}
