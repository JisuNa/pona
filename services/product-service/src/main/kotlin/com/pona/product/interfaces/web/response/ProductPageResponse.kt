package com.pona.product.interfaces.web.response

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
            result.query.page,
            result.query.size,
            result.totalElements,
            result.totalPages,
        )
    }
}
