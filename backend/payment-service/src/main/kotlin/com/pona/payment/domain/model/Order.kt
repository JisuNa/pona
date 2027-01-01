package com.pona.payment.domain.model

data class Order(
    val id: Long,
    val status: OrderStatus,
    val totalAmount: Long,
    val items: List<Item>,
) {
    init {
        require(totalAmount >= 1) { "주문 금액은 1 이상이어야 합니다" }
        require(items.isNotEmpty()) { "주문 상품이 없습니다" }
    }

    fun displayName(): String {
        val suffix = if (items.size > 1) " 외 ${items.size - 1}건" else ""
        val productName = items.minBy { it.skuId }.productName
        return productName.take(MAX_NAME_LENGTH - suffix.length).dropLastWhile { it.isHighSurrogate() } + suffix
    }

    data class Item(
        val skuId: Long,
        val productName: String,
    )

    private companion object {
        const val MAX_NAME_LENGTH = 100
    }
}
