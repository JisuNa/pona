package com.pona.order.domain.model

import com.pona.order.domain.exception.requireInput
import com.pona.order.domain.vo.ShippingAddress

data class NewOrder(
    val items: List<Item>,
    val shippingAddress: ShippingAddress,
) {
    init {
        requireInput(items.size in 1..MAX_ITEMS, "주문 상품은 1~${MAX_ITEMS}종이어야 합니다")
        requireInput(items.distinctBy { it.skuId }.size == items.size, "같은 SKU를 중복해서 주문할 수 없습니다")
    }

    fun hasSameContent(existing: OrderDetail): Boolean =
        shippingAddress == existing.shippingAddress &&
            items.toSet() == existing.items.map { Item(it.skuId, it.quantity, it.unitPrice) }.toSet()

    data class Item(
        val skuId: Long,
        val quantity: Int,
        val expectedUnitPrice: Long,
    ) {
        init {
            requireInput(skuId >= 1, "SKU ID는 1 이상이어야 합니다")
            requireInput(quantity >= 1, "수량은 1 이상이어야 합니다")
            requireInput(expectedUnitPrice >= 1, "가격은 1 이상이어야 합니다")
        }
    }

    companion object {
        private const val MAX_ITEMS = 100
    }
}
