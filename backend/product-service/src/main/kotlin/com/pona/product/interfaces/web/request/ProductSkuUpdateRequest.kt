package com.pona.product.interfaces.web.request

import com.pona.product.domain.model.ProductSkuInfo

data class ProductSkuUpdateRequest(
    val skuCode: String,
    val price: Long,
) {
    fun toDomain(): ProductSkuInfo = ProductSkuInfo(skuCode, price)
}
