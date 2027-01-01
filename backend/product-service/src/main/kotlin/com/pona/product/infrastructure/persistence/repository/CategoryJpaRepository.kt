package com.pona.product.infrastructure.persistence.repository

import com.pona.product.infrastructure.persistence.entity.CategoryEntity
import org.springframework.data.jpa.repository.JpaRepository

interface CategoryJpaRepository : JpaRepository<CategoryEntity, Long>
