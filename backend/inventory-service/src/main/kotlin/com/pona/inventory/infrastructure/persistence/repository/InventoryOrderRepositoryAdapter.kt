package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.domain.model.InventoryOrderStatus
import com.pona.inventory.domain.repository.InventoryOrderRepository
import org.springframework.stereotype.Repository

@Repository
class InventoryOrderRepositoryAdapter(
    private val inventoryOrderJpaRepository: InventoryOrderJpaRepository,
) : InventoryOrderRepository {
    override fun saveDecreasedIfAbsent(orderId: Long): Boolean =
        inventoryOrderJpaRepository.saveDecreasedIfAbsent(orderId) == 1

    override fun saveCancelledOrLock(orderId: Long) {
        inventoryOrderJpaRepository.saveCancelledOrLock(orderId)
    }

    override fun findStatus(orderId: Long): InventoryOrderStatus =
        inventoryOrderJpaRepository.findById(orderId).orElseThrow().status

    override fun updateStatus(orderId: Long, from: InventoryOrderStatus, to: InventoryOrderStatus): Boolean =
        inventoryOrderJpaRepository.updateStatus(orderId, from, to) == 1
}
