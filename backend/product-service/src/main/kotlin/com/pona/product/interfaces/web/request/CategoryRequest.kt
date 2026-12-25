package com.pona.product.interfaces.web.request

import com.pona.product.domain.model.CategoryInput

data class CategoryRequest(
    val parentId: Long?,
    val name: String,
    val sortOrder: Int,
) {
    fun toDomain(): CategoryInput = CategoryInput(parentId, name, sortOrder)
}
