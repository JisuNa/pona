package com.pona.order.application.port.out

import com.pona.order.domain.model.StockItem

interface InventoryClient {
    fun decreaseStock(orderId: Long, items: List<StockItem>): InventoryResult

    fun restoreStock(orderId: Long): InventoryResult
}
