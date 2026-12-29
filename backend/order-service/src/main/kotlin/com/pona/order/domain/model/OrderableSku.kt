package com.pona.order.domain.model

import com.pona.order.domain.vo.SelectedOption

data class OrderableSku(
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
