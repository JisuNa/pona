package com.pona.product.domain.repository

import com.pona.product.domain.model.Brand

interface BrandRepository {
    fun findAll(): List<Brand>

    fun existsById(id: Long): Boolean
}
