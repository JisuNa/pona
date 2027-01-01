package com.pona.product.infrastructure.persistence.repository

import com.pona.product.infrastructure.persistence.entity.ProductEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface ProductJpaRepository : JpaRepository<ProductEntity, Long> {
    @Query(
        """
        SELECT DENSE_RANK() OVER (ORDER BY t.name)
        FROM JSON_TABLE(:names, '$[*]' COLUMNS (
            position FOR ORDINALITY,
            name VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci PATH '$'
        )) t
        ORDER BY t.position
        """,
        nativeQuery = true,
    )
    fun findOptionNameKeys(names: String): List<Number>
}
