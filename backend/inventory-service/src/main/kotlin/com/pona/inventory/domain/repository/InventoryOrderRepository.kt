package com.pona.inventory.domain.repository

import com.pona.inventory.domain.model.InventoryOrderStatus

interface InventoryOrderRepository {
    fun saveDecreasedIfAbsent(orderId: Long): Boolean

    fun saveCancelledOrLock(orderId: Long)

    fun findStatus(orderId: Long): InventoryOrderStatus

    fun updateStatus(orderId: Long, from: InventoryOrderStatus, to: InventoryOrderStatus): Boolean
}
