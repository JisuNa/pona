package com.pona.inventory.interfaces.web.request

import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.domain.model.InitialInventories

data class InventoryAddRequest(
    val items: List<Item?>,
) {
    fun toDomain(): InitialInventories = InitialInventories(
        items.map {
            if (it == null) throw BaseException(ErrorCode.INVALID_INPUT)
            InitialInventories.Item(it.skuId, it.quantity)
        },
    )

    data class Item(
        val skuId: Long,
        val quantity: Int,
    )
}
