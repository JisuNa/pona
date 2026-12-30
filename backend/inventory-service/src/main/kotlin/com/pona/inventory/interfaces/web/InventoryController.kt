package com.pona.inventory.interfaces.web

import com.pona.inventory.application.InventoryService
import com.pona.inventory.domain.exception.requireInput
import com.pona.inventory.interfaces.web.request.InventoryAddRequest
import com.pona.inventory.interfaces.web.request.InventoryDecreaseRequest
import com.pona.inventory.interfaces.web.response.InventoryOrderResponse
import com.pona.inventory.interfaces.web.response.common.BaseResponse
import com.pona.inventory.interfaces.web.response.common.SingleResponse
import com.pona.inventory.interfaces.web.response.common.SuccessCode
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/internal")
class InventoryController(
    private val inventoryService: InventoryService,
) {
    @PostMapping("/inventories")
    fun addInventories(@RequestBody request: InventoryAddRequest): BaseResponse {
        inventoryService.addInventories(request.toDomain())
        return BaseResponse(SuccessCode.OK)
    }

    @PostMapping("/orders/{orderId}/decrease")
    fun decreaseInventory(
        @PathVariable orderId: Long,
        @RequestBody request: InventoryDecreaseRequest,
    ): SingleResponse<InventoryOrderResponse> {
        requireOrderId(orderId)
        return SingleResponse(InventoryOrderResponse(inventoryService.decreaseInventory(orderId, request.toDomain())))
    }

    @PostMapping("/orders/{orderId}/restore")
    fun restoreInventory(@PathVariable orderId: Long): SingleResponse<InventoryOrderResponse> {
        requireOrderId(orderId)
        return SingleResponse(InventoryOrderResponse(inventoryService.restoreInventory(orderId)))
    }

    private fun requireOrderId(orderId: Long) = requireInput(orderId >= 1, "주문 ID는 1 이상이어야 합니다")
}
