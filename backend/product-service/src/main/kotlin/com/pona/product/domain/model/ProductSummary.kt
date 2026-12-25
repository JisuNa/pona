package com.pona.product.domain.model

data class ProductSummary(
    val id: Long,
    val categoryId: Long,
    val name: String,
    val price: Long,
    val soldOut: Boolean,
)
