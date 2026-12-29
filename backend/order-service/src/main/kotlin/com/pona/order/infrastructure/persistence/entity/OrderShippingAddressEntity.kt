package com.pona.order.infrastructure.persistence.entity

import com.pona.order.domain.vo.ShippingAddress
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "order_shipping_address")
class OrderShippingAddressEntity(
    @Id
    val orderId: Long,
    val recipientName: String,
    val recipientPhone: String,
    val postalCode: String,
    val address: String,
    val addressDetail: String?,
) {
    fun toDomain(): ShippingAddress =
        ShippingAddress(recipientName, recipientPhone, postalCode, address, addressDetail)

    companion object {
        fun from(orderId: Long, address: ShippingAddress): OrderShippingAddressEntity = OrderShippingAddressEntity(
            orderId,
            address.recipientName,
            address.recipientPhone,
            address.postalCode,
            address.address,
            address.addressDetail,
        )
    }
}
