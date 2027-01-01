package com.pona.product.infrastructure.persistence.repository

import com.pona.product.infrastructure.persistence.entity.ProductSkuEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface ProductSkuJpaRepository : JpaRepository<ProductSkuEntity, Long> {
    @Modifying
    @Query(
        """
        UPDATE product_sku SET stock = stock + :delta
        WHERE id = :id AND stock >= -:delta AND stock <= 2147483647 - :delta
        """,
        nativeQuery = true,
    )
    fun adjustStock(id: Long, delta: Int): Int
}
