package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.model.ProductStatus
import com.pona.product.infrastructure.persistence.entity.ProductEntity
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface JpaProductRepository : JpaRepository<ProductEntity, Long> {
    @EntityGraph(attributePaths = ["options"])
    fun findByIdAndStatus(id: Long, status: ProductStatus): ProductEntity?
}
