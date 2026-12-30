package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.domain.model.InventoryOrderStatus
import com.pona.inventory.domain.repository.InventoryOrderRepository
import com.pona.inventory.infrastructure.persistence.entity.InventoryOrderEntity
import jakarta.persistence.EntityManager
import jakarta.persistence.LockModeType
import org.springframework.stereotype.Repository

@Repository
class InventoryOrderRepositoryAdapter(
    private val entityManager: EntityManager,
) : InventoryOrderRepository {
    override fun saveDecreasedIfAbsent(orderId: Long): Boolean = entityManager
        .createNativeQuery("INSERT IGNORE INTO inventory_order (order_id, status) VALUES (:orderId, 'DECREASED')")
        .setParameter("orderId", orderId)
        .executeUpdate() == 1

    override fun saveCancelledOrLock(orderId: Long) {
        entityManager
            .createNativeQuery(
                """
                INSERT INTO inventory_order (order_id, status) VALUES (:orderId, 'CANCELLED')
                ON DUPLICATE KEY UPDATE status = status
                """,
            )
            .setParameter("orderId", orderId)
            .executeUpdate()
    }

    override fun findStatus(orderId: Long): InventoryOrderStatus =
        entityManager.find(InventoryOrderEntity::class.java, orderId, LockModeType.PESSIMISTIC_READ).status

    override fun updateStatus(orderId: Long, from: InventoryOrderStatus, to: InventoryOrderStatus): Boolean = entityManager
        .createQuery("UPDATE InventoryOrderEntity o SET o.status = :to WHERE o.orderId = :orderId AND o.status = :from")
        .setParameter("to", to)
        .setParameter("orderId", orderId)
        .setParameter("from", from)
        .executeUpdate() == 1
}
