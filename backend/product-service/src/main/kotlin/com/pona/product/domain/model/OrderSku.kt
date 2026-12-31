package com.pona.product.domain.model

import com.pona.product.domain.vo.SelectedOption

data class OrderSku(
    val skuId: Long,
    val skuCode: String,
    val unitPrice: Long,
    val skuStatus: ProductSkuStatus,
    val productId: Long,
    val productName: String,
    val productImageUrl: String?,
    val productStatus: ProductStatus,
    val brandId: Long,
    val brandName: String,
    val selectedOptions: List<SelectedOption>,
) {
    val onSale: Boolean get() = productStatus == ProductStatus.ON_SALE && skuStatus == ProductSkuStatus.ON_SALE
}
