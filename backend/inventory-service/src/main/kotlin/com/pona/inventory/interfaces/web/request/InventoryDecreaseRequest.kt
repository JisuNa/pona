package com.pona.inventory.interfaces.web.request

import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.domain.model.OrderItems

data class InventoryDecreaseRequest(
    val items: List<Item?>,
) {
    fun toDomain(): OrderItems = OrderItems(
        items.map {
            if (it == null) throw BaseException(ErrorCode.INVALID_INPUT)
            OrderItems.Item(it.skuId, it.quantity)
        },
    )

    data class Item(
        val skuId: Long,
        val quantity: Int,
    )
}
