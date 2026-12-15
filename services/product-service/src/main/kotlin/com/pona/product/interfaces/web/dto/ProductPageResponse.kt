package com.pona.product.interfaces.web.dto

import com.pona.product.domain.model.ProductPage

data class ProductPageResponse(
    val items: List<ProductSummaryResponse>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Long,
) {
    companion object {
        fun from(result: ProductPage): ProductPageResponse = ProductPageResponse(
            result.items.map { ProductSummaryResponse.from(it) },
            result.page,
            result.size,
            result.totalElements,
            (result.totalElements + result.size - 1) / result.size,
        )
    }
}
