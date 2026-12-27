package com.pona.product.domain.model

data class ProductSummary(
    val id: Long,
    val categoryId: Long,
    val brandId: Long,
    val brandName: String,
    val name: String,
    val imageUrl: String?,
    val price: Long,
    val soldOut: Boolean,
)
