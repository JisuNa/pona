package com.pona.order.infrastructure.persistence.entity

import com.pona.order.domain.vo.ShippingAddress
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import org.springframework.data.domain.Persistable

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
) : Persistable<Long> {
    @Transient
    private var new: Boolean = true

    override fun getId(): Long = orderId

    override fun isNew(): Boolean = new

    @PostPersist
    @PostLoad
    protected fun markNotNew() {
        new = false
    }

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
