package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.OrderSku
import com.pona.product.domain.vo.SelectedOption

data class SkuListResponse(
    val items: List<Item>,
) {
    data class Item(
        val skuId: Long,
        val onSale: Boolean,
        val skuCode: String,
        val productId: Long,
        val productName: String,
        val productImageUrl: String?,
        val brandId: Long,
        val brandName: String,
        val selectedOptions: List<SelectedOption>,
        val unitPrice: Long,
    )

    companion object {
        fun from(skus: List<OrderSku>): SkuListResponse = SkuListResponse(
            skus.map {
                Item(
                    it.skuId,
                    it.onSale,
                    it.skuCode,
                    it.productId,
                    it.productName,
                    it.productImageUrl,
                    it.brandId,
                    it.brandName,
                    it.selectedOptions,
                    it.unitPrice,
                )
            },
        )
    }
}
