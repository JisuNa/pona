package com.pona.product.domain.model

data class ProductAdminSummary(
    val id: Long,
    val categoryId: Long,
    val name: String,
    val status: ProductStatus,
    val price: Long?,
    val stock: Long,
)
