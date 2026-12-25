package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.ProductSummary

data class ProductSummaryResponse(
    val id: Long,
    val categoryId: Long,
    val name: String,
    val price: Long,
    val soldOut: Boolean,
) {
    companion object {
        fun from(product: ProductSummary): ProductSummaryResponse =
            ProductSummaryResponse(product.id, product.categoryId, product.name, product.price, product.soldOut)
    }
}
