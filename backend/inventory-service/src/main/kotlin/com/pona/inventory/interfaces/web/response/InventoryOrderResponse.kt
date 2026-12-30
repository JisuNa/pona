package com.pona.inventory.interfaces.web.response

import com.pona.inventory.domain.model.InventoryOrderStatus

data class InventoryOrderResponse(
    val status: InventoryOrderStatus,
)
