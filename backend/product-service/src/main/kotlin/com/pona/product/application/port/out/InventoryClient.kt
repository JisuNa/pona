package com.pona.product.application.port.out

import com.pona.product.domain.model.InitialInventory

interface InventoryClient {
    fun addInventories(items: List<InitialInventory>)
}
