package com.pona.product.infrastructure.client

import com.pona.product.domain.model.InitialInventory

data class InventoryAddRequest(
    val items: List<InitialInventory>,
)
