package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.ProductSummary

data class ProductSummaryResponse(
    val id: Long,
    val categoryId: Long,
    val brandId: Long,
    val brandName: String,
    val name: String,
    val imageUrl: String?,
    val price: Long,
    val soldOut: Boolean,
) {
    companion object {
        fun from(product: ProductSummary): ProductSummaryResponse = ProductSummaryResponse(
            product.id,
            product.categoryId,
            product.brandId,
            product.brandName,
            product.name,
            product.imageUrl,
            product.price,
            product.soldOut,
        )
    }
}
