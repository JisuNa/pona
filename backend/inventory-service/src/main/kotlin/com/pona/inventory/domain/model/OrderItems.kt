package com.pona.inventory.domain.model

import com.pona.inventory.domain.exception.requireInput

data class OrderItems(
    val items: List<Item>,
) {
    init {
        requireInput(items.size in 1..MAX_ITEMS, "주문 상품은 1~${MAX_ITEMS}종이어야 합니다")
        requireInput(items.distinctBy { it.skuId }.size == items.size, "같은 SKU를 중복해서 주문할 수 없습니다")
    }

    data class Item(
        val skuId: Long,
        val quantity: Int,
    ) {
        init {
            requireInput(skuId >= 1, "SKU ID는 1 이상이어야 합니다")
            requireInput(quantity >= 1, "수량은 1 이상이어야 합니다")
        }
    }

    companion object {
        private const val MAX_ITEMS = 100
    }
}
