package com.pona.order.interfaces.web.request

import com.pona.order.domain.model.NewOrder
import com.pona.order.domain.model.ShippingAddress

data class OrderCreateRequest(
    val items: List<Item>,
    val shippingAddress: Address,
) {
    fun toDomain(): NewOrder = NewOrder(
        items.map { NewOrder.Item(it.skuId, it.quantity, it.expectedUnitPrice) },
        ShippingAddress(
            shippingAddress.recipientName.trim(),
            shippingAddress.recipientPhone.trim(),
            shippingAddress.postalCode.trim(),
            shippingAddress.address.trim(),
            shippingAddress.addressDetail?.trim()?.ifEmpty { null },
        ),
    )

    data class Item(
        val skuId: Long,
        val quantity: Int,
        val expectedUnitPrice: Long,
    )

    data class Address(
        val recipientName: String,
        val recipientPhone: String,
        val postalCode: String,
        val address: String,
        val addressDetail: String?,
    )
}
