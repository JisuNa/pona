package com.pona.inventory.domain.model

data class InventoryChange(
    val skuId: Long,
    val orderId: Long?,
    val reason: Reason,
    val quantityChange: Int,
) {
    enum class Reason {
        INITIAL,
        ORDER,
        RESTORE,
    }
}
