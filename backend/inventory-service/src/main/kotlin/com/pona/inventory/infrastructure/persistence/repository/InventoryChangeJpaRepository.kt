package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.domain.model.InventoryChange
import com.pona.inventory.infrastructure.persistence.entity.InventoryChangeEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock

interface InventoryChangeJpaRepository : JpaRepository<InventoryChangeEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_READ)
    fun findFirstBySkuIdAndReason(skuId: Long, reason: InventoryChange.Reason): InventoryChangeEntity

    fun findByOrderIdAndReasonOrderBySkuId(orderId: Long, reason: InventoryChange.Reason): List<InventoryChangeEntity>
}
