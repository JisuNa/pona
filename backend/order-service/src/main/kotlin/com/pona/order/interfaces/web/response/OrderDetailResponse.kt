package com.pona.order.interfaces.web.response

import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.ShippingAddress
import java.time.Instant

data class OrderDetailResponse(
    val id: Long,
    val status: OrderStatus,
    val totalAmount: Long,
    val paymentExpiresAt: Instant,
    val createdAt: Instant,
    val items: List<Item>,
    val shippingAddress: Address,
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

    data class Address(
        val recipientName: String,
        val recipientPhone: String,
        val postalCode: String,
        val address: String,
        val addressDetail: String?,
    )

    companion object {
        fun from(order: OrderDetail): OrderDetailResponse = OrderDetailResponse(
            order.summary.id,
            order.summary.status,
            order.summary.totalAmount,
            order.summary.paymentExpiresAt,
            order.summary.createdAt,
            order.items.map { item(it) },
            address(order.shippingAddress),
        )

        private fun item(item: OrderDetail.Item): Item = Item(
            item.skuId,
            item.productId,
            item.productName,
            item.productImageUrl,
            item.brandId,
            item.brandName,
            item.selectedOptions.map { SelectedOption(it.name, it.value) },
            item.unitPrice,
            item.quantity,
        )

        private fun address(address: ShippingAddress): Address = Address(
            address.recipientName,
            address.recipientPhone,
            address.postalCode,
            address.address,
            address.addressDetail,
        )
    }
}
