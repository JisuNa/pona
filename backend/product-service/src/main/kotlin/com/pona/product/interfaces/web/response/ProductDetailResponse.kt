package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.Product

data class ProductDetailResponse(
    val id: Long,
    val categoryId: Long,
    val name: String,
    val description: String,
    val optionGroups: List<ProductOptionGroupResponse>,
    val skus: List<ProductSkuResponse>,
) {
    companion object {
        fun from(product: Product): ProductDetailResponse = ProductDetailResponse(
            product.id,
            product.categoryId,
            product.name,
            product.description,
            product.optionGroups.map { ProductOptionGroupResponse.from(it) },
            product.skus.map { ProductSkuResponse.from(it) },
        )
    }
}
