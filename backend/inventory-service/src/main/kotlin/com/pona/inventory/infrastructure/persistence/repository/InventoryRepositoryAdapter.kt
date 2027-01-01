package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.domain.model.InventoryChange
import com.pona.inventory.domain.model.OrderItems
import com.pona.inventory.domain.repository.InventoryRepository
import com.pona.inventory.infrastructure.persistence.entity.InventoryChangeEntity
import com.pona.inventory.infrastructure.persistence.entity.SoldOutOutboxEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
class InventoryRepositoryAdapter(
    private val entityManager: EntityManager,
    private val inventoryJpaRepository: InventoryJpaRepository,
    private val inventoryChangeJpaRepository: InventoryChangeJpaRepository,
    private val soldOutOutboxJpaRepository: SoldOutOutboxJpaRepository,
) : InventoryRepository {
    override fun saveIfAbsent(skuId: Long, quantity: Int): Boolean =
        inventoryJpaRepository.saveIfAbsent(skuId, quantity) == 1

    // TODO: 재고 차감 정책 변경 예정
    override fun findInitialQuantity(skuId: Long): Int =
        inventoryChangeJpaRepository.findFirstBySkuIdAndReason(skuId, InventoryChange.Reason.INITIAL).quantityChange

    override fun decreaseAllOrNone(items: List<OrderItems.Item>): Boolean {
        entityManager.createNativeQuery("SAVEPOINT before_decrease").executeUpdate()
        val failed = items.firstOrNull { inventoryJpaRepository.decrease(it.skuId, it.quantity.toLong()) != 1 } ?: return true
        if (!inventoryJpaRepository.existsById(failed.skuId)) throw BaseException(ErrorCode.INVENTORY_NOT_READY)
        entityManager.createNativeQuery("ROLLBACK TO SAVEPOINT before_decrease").executeUpdate()
        return false
    }

    override fun increase(skuId: Long, quantity: Int) {
        val updated = inventoryJpaRepository.increase(skuId, quantity.toLong())
        check(updated == 1) { "SKU ${skuId}의 재고가 없습니다" }
    }

    override fun findOrderChanges(orderId: Long): List<InventoryChange> = inventoryChangeJpaRepository
        .findByOrderIdAndReasonOrderBySkuId(orderId, InventoryChange.Reason.ORDER)
        .map { it.toDomain() }

    override fun saveChangeAndSoldOut(change: InventoryChange) {
        inventoryChangeJpaRepository.save(InventoryChangeEntity.from(change))
        val quantity = inventoryJpaRepository.findQuantity(change.skuId)
        if (quantity == 0L || quantity == change.quantityChange.toLong()) {
            soldOutOutboxJpaRepository.save(SoldOutOutboxEntity(change.skuId, quantity == 0L))
        }
    }
}
