package com.pona.inventory.domain.model

import com.pona.inventory.domain.exception.requireInput

data class InitialInventories(
    val items: List<Item>,
) {
    init {
        requireInput(items.isNotEmpty(), "등록할 SKU는 1개 이상이어야 합니다")
        requireInput(items.distinctBy { it.skuId }.size == items.size, "같은 SKU를 중복해서 등록할 수 없습니다")
    }

    data class Item(
        val skuId: Long,
        val quantity: Int,
    ) {
        init {
            requireInput(skuId >= 1, "SKU ID는 1 이상이어야 합니다")
            requireInput(quantity in 0..MAX_QUANTITY, "초기 수량은 0~${MAX_QUANTITY}이어야 합니다")
        }
    }

    companion object {
        private const val MAX_QUANTITY = 1_000_000_000
    }
}
