package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.domain.model.InventoryChange
import com.pona.inventory.domain.model.OrderItems
import com.pona.inventory.domain.repository.InventoryRepository
import com.pona.inventory.infrastructure.persistence.entity.InventoryChangeEntity
import com.pona.inventory.infrastructure.persistence.entity.InventoryEntity
import com.pona.inventory.infrastructure.persistence.entity.SoldOutOutboxEntity
import jakarta.persistence.EntityManager
import jakarta.persistence.LockModeType
import org.springframework.stereotype.Repository

@Repository
class InventoryRepositoryAdapter(
    private val entityManager: EntityManager,
) : InventoryRepository {
    override fun saveIfAbsent(skuId: Long, quantity: Int): Boolean = entityManager
        .createNativeQuery("INSERT IGNORE INTO inventory (sku_id, quantity) VALUES (:skuId, :quantity)")
        .setParameter("skuId", skuId)
        .setParameter("quantity", quantity)
        .executeUpdate() == 1

    override fun findInitialQuantity(skuId: Long): Int = entityManager
        .createQuery(
            "SELECT c FROM InventoryChangeEntity c WHERE c.skuId = :skuId AND c.reason = :reason",
            InventoryChangeEntity::class.java,
        )
        .setParameter("skuId", skuId)
        .setParameter("reason", InventoryChange.Reason.INITIAL)
        .setLockMode(LockModeType.PESSIMISTIC_READ)
        .setMaxResults(1)
        .singleResult
        .quantityChange

    override fun decreaseAllOrNone(items: List<OrderItems.Item>): Boolean {
        entityManager.createNativeQuery("SAVEPOINT before_decrease").executeUpdate()
        val failed = items.firstOrNull { !decrease(it) } ?: return true
        if (!exists(failed.skuId)) throw BaseException(ErrorCode.INVENTORY_NOT_READY)
        entityManager.createNativeQuery("ROLLBACK TO SAVEPOINT before_decrease").executeUpdate()
        return false
    }

    override fun increase(skuId: Long, quantity: Int) {
        val updated = entityManager
            .createQuery("UPDATE InventoryEntity i SET i.quantity = i.quantity + :quantity WHERE i.skuId = :skuId")
            .setParameter("quantity", quantity.toLong())
            .setParameter("skuId", skuId)
            .executeUpdate()
        check(updated == 1) { "SKU ${skuId}의 재고가 없습니다" }
    }

    override fun findOrderChanges(orderId: Long): List<InventoryChange> = entityManager
        .createQuery(
            "SELECT c FROM InventoryChangeEntity c WHERE c.orderId = :orderId AND c.reason = :reason ORDER BY c.skuId",
            InventoryChangeEntity::class.java,
        )
        .setParameter("orderId", orderId)
        .setParameter("reason", InventoryChange.Reason.ORDER)
        .resultList
        .map { it.toDomain() }

    override fun saveChangeAndSoldOut(change: InventoryChange) {
        entityManager.persist(InventoryChangeEntity.from(change))
        val quantity = findQuantity(change.skuId)
        if (quantity == 0L || quantity == change.quantityChange.toLong()) {
            entityManager.persist(SoldOutOutboxEntity(change.skuId, quantity == 0L))
        }
    }

    private fun decrease(item: OrderItems.Item): Boolean = entityManager
        .createQuery(
            """
            UPDATE InventoryEntity i SET i.quantity = i.quantity - :quantity
            WHERE i.skuId = :skuId AND i.quantity >= :quantity
            """,
        )
        .setParameter("quantity", item.quantity.toLong())
        .setParameter("skuId", item.skuId)
        .executeUpdate() == 1

    private fun exists(skuId: Long): Boolean =
        entityManager.find(InventoryEntity::class.java, skuId, LockModeType.PESSIMISTIC_READ) != null

    private fun findQuantity(skuId: Long): Long = entityManager
        .createQuery("SELECT i.quantity FROM InventoryEntity i WHERE i.skuId = :skuId", Long::class.javaObjectType)
        .setParameter("skuId", skuId)
        .singleResult
}
