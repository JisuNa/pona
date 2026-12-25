package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.Product

data class ProductSkuResponse(
    val id: Long,
    val price: Long,
    val soldOut: Boolean,
    val optionValueIds: List<Long>,
) {
    companion object {
        fun from(sku: Product.Sku): ProductSkuResponse =
            ProductSkuResponse(sku.id, sku.price, sku.soldOut, sku.optionValueIds)
    }
}
