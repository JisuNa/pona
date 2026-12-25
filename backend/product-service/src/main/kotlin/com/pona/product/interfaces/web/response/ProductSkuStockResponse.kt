package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.ProductSkuStatus
import com.pona.product.domain.model.ProductSkuStock

data class ProductSkuStockResponse(
    val skuId: Long,
    val skuCode: String,
    val productId: Long,
    val productName: String,
    val optionText: String?,
    val status: ProductSkuStatus,
    val stock: Int,
) {
    companion object {
        fun from(sku: ProductSkuStock): ProductSkuStockResponse = ProductSkuStockResponse(
            sku.skuId,
            sku.skuCode,
            sku.productId,
            sku.productName,
            sku.optionText,
            sku.status,
            sku.stock,
        )
    }
}
