package com.pona.order.infrastructure.persistence.entity

import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.vo.SelectedOption
import jakarta.persistence.Embeddable
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

@Embeddable
class OrderItemEmbeddable(
    val skuId: Long,
    val skuCode: String,
    val productId: Long,
    val productName: String,
    val productImageUrl: String?,
    val brandId: Long,
    val brandName: String,
    @JdbcTypeCode(SqlTypes.JSON)
    val selectedOptions: List<SelectedOption>,
    val unitPrice: Long,
    val quantity: Int,
) {
    fun toDomain(): OrderDetail.Item = OrderDetail.Item(
        skuId,
        productId,
        productName,
        productImageUrl,
        brandId,
        brandName,
        selectedOptions,
        unitPrice,
        quantity,
    )

    companion object {
        fun from(item: Order.Item): OrderItemEmbeddable = OrderItemEmbeddable(
            item.sku.skuId,
            item.sku.skuCode,
            item.sku.productId,
            item.sku.productName,
            item.sku.productImageUrl,
            item.sku.brandId,
            item.sku.brandName,
            item.sku.selectedOptions,
            item.sku.unitPrice,
            item.quantity,
        )
    }
}
