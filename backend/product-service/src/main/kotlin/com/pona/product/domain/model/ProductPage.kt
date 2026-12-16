package com.pona.product.domain.model

data class ProductPage(
    val items: List<Summary>,
    val query: PageQuery,
    val totalElements: Long,
) {
    val totalPages: Long get() = (totalElements + query.size - 1) / query.size

    data class Summary(
        val id: Long,
        val categoryId: Long,
        val name: String,
        val price: Long,
    )
}
