package com.pona.product.interfaces.web.request

import com.pona.product.domain.model.NewProductSku
import com.pona.product.domain.model.ProductSkuInfo
import com.pona.product.domain.model.ProductSkuStatus

data class ProductSkuCreateRequest(
    val skuCode: String,
    val price: Long,
    val stock: Int,
    val status: ProductSkuStatus,
    val optionValueIds: List<Long>,
) {
    fun toDomain(): NewProductSku = NewProductSku(ProductSkuInfo(skuCode, price), stock, status)
}
