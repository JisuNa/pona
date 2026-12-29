package com.pona.order.domain.model

import com.pona.order.domain.vo.ShippingAddress

data class OrderDetail(
    val summary: OrderSummary,
    val items: List<Item>,
    val shippingAddress: ShippingAddress,
) {
    data class Item(
        val skuId: Long,
        val productId: Long,
        val productName: String,
        val productImageUrl: String?,
        val brandId: Long,
        val brandName: String,
        val selectedOptions: List<SelectedOption>,
        val unitPrice: Long,
        val quantity: Int,
    )

    data class SelectedOption(
        val name: String,
        val value: String,
    )
}
