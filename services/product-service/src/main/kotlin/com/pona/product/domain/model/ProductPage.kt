package com.pona.product.domain.model

data class ProductPage(
    val items: List<ProductSummary>,
    val query: PageQuery,
    val totalElements: Long,
) {
    val totalPages: Long get() = (totalElements + query.size - 1) / query.size
}
