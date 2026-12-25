package com.pona.product.domain.repository

import com.pona.product.domain.model.CategoryInput
import com.pona.product.domain.model.CategoryTree

interface CategoryRepository {
    fun findTree(): CategoryTree

    fun create(input: CategoryInput): Long

    fun update(id: Long, input: CategoryInput)

    fun delete(id: Long): Boolean
}
