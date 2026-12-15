package com.pona.product.domain.model

data class ProductPage(
    val items: List<ProductSummary>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
)
