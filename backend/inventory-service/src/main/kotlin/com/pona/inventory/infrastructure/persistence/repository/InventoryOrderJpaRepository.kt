package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.domain.model.InventoryOrderStatus
import com.pona.inventory.infrastructure.persistence.entity.InventoryOrderEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface InventoryOrderJpaRepository : JpaRepository<InventoryOrderEntity, Long> {
    @Modifying
    @Query("INSERT IGNORE INTO inventory_order (order_id, status) VALUES (:orderId, 'DECREASED')", nativeQuery = true)
    fun saveDecreasedIfAbsent(orderId: Long): Int

    @Modifying
    @Query(
        """
        INSERT INTO inventory_order (order_id, status) VALUES (:orderId, 'CANCELLED')
        ON DUPLICATE KEY UPDATE status = status
        """,
        nativeQuery = true,
    )
    fun saveCancelledOrLock(orderId: Long): Int

    @Modifying
    @Query("UPDATE InventoryOrderEntity o SET o.status = :to WHERE o.orderId = :orderId AND o.status = :from")
    fun updateStatus(orderId: Long, from: InventoryOrderStatus, to: InventoryOrderStatus): Int
}
