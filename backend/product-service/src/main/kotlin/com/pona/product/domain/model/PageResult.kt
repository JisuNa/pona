package com.pona.product.domain.model

data class PageResult<T>(
    val items: List<T>,
    val query: PageQuery,
    val totalElements: Long,
) {
    val totalPages: Long get() = (totalElements + query.size - 1) / query.size
}
