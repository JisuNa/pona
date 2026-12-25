package com.pona.product.domain.model

data class Category(
    val id: Long,
    val parentId: Long?,
    val name: String,
    val sortOrder: Int,
)
