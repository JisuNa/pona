package com.pona.product.infrastructure.persistence.repository

import com.pona.product.infrastructure.persistence.entity.ProductEntity
import org.springframework.data.jpa.repository.JpaRepository

interface ProductJpaRepository : JpaRepository<ProductEntity, Long>
