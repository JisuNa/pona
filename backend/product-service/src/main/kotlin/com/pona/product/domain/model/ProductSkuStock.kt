package com.pona.product.domain.model

data class ProductSkuStock(
    val skuId: Long,
    val skuCode: String,
    val productId: Long,
    val productName: String,
    val optionText: String?,
    val status: ProductSkuStatus,
    val stock: Int,
)
