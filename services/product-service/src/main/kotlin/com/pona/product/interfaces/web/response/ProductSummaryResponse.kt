package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.ProductPage

data class ProductSummaryResponse(
    val id: Long,
    val categoryId: Long,
    val name: String,
    val price: Long,
) {
    companion object {
        fun from(product: ProductPage.Summary): ProductSummaryResponse =
            ProductSummaryResponse(product.id, product.categoryId, product.name, product.price)
    }
}
