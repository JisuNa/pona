package com.pona.inventory.domain.repository

import com.pona.inventory.domain.model.InventoryChange
import com.pona.inventory.domain.model.OrderItems

interface InventoryRepository {
    fun saveIfAbsent(skuId: Long, quantity: Int): Boolean

    fun findInitialQuantity(skuId: Long): Int

    fun decreaseAllOrNone(items: List<OrderItems.Item>): Boolean

    fun increase(skuId: Long, quantity: Int)

    fun findOrderChanges(orderId: Long): List<InventoryChange>

    fun saveChangeAndSoldOut(change: InventoryChange)
}
