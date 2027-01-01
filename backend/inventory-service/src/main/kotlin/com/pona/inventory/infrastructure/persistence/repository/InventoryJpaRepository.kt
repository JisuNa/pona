package com.pona.inventory.infrastructure.persistence.repository

import com.pona.inventory.infrastructure.persistence.entity.InventoryEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface InventoryJpaRepository : JpaRepository<InventoryEntity, Long> {
    @Modifying
    @Query("INSERT IGNORE INTO inventory (sku_id, quantity) VALUES (:skuId, :quantity)", nativeQuery = true)
    fun saveIfAbsent(skuId: Long, quantity: Int): Int

    @Modifying
    @Query(
        """
        UPDATE InventoryEntity i SET i.quantity = i.quantity - :quantity
        WHERE i.skuId = :skuId AND i.quantity >= :quantity
        """,
    )
    fun decrease(skuId: Long, quantity: Long): Int

    @Modifying
    @Query("UPDATE InventoryEntity i SET i.quantity = i.quantity + :quantity WHERE i.skuId = :skuId")
    fun increase(skuId: Long, quantity: Long): Int

    @Query("SELECT i.quantity FROM InventoryEntity i WHERE i.skuId = :skuId")
    fun findQuantity(skuId: Long): Long
}
