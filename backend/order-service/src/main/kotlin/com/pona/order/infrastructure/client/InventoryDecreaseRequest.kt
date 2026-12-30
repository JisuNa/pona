package com.pona.order.infrastructure.client

import com.pona.order.domain.model.StockItem

data class InventoryDecreaseRequest(
    val items: List<StockItem>,
)
