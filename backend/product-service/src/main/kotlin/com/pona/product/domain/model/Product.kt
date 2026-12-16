package com.pona.product.domain.model

data class Product(
    val id: Long,
    val categoryId: Long,
    val name: String,
    val description: String,
    val status: ProductStatus,
    val options: List<Option>,
) {
    data class Option(
        val id: Long,
        val name: String,
        val price: Long,
    )
}
