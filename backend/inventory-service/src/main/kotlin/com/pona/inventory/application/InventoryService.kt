package com.pona.inventory.application

import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.domain.model.InitialInventories
import com.pona.inventory.domain.model.InventoryChange
import com.pona.inventory.domain.model.InventoryOrderStatus
import com.pona.inventory.domain.model.OrderItems
import com.pona.inventory.domain.repository.InventoryOrderRepository
import com.pona.inventory.domain.repository.InventoryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class InventoryService(
    private val inventoryRepository: InventoryRepository,
    private val inventoryOrderRepository: InventoryOrderRepository,
) {
    @Transactional
    fun addInventories(initial: InitialInventories) {
        initial.items.sortedBy { it.skuId }.forEach {
            if (inventoryRepository.saveIfAbsent(it.skuId, it.quantity)) {
                inventoryRepository.saveChangeAndSoldOut(
                    InventoryChange(it.skuId, null, InventoryChange.Reason.INITIAL, it.quantity),
                )
            } else if (inventoryRepository.findInitialQuantity(it.skuId) != it.quantity) {
                throw BaseException(ErrorCode.INITIAL_QUANTITY_CONFLICT)
            }
        }
    }

    @Transactional
    fun decreaseInventory(orderId: Long, order: OrderItems): InventoryOrderStatus {
        if (!inventoryOrderRepository.saveDecreasedIfAbsent(orderId)) return inventoryOrderRepository.findStatus(orderId)
        val items = order.items.sortedBy { it.skuId }
        if (!inventoryRepository.decreaseAllOrNone(items)) {
            inventoryOrderRepository.updateStatus(orderId, InventoryOrderStatus.DECREASED, InventoryOrderStatus.REJECTED)
            return InventoryOrderStatus.REJECTED
        }
        items.forEach {
            inventoryRepository.saveChangeAndSoldOut(
                InventoryChange(it.skuId, orderId, InventoryChange.Reason.ORDER, -it.quantity),
            )
        }
        return InventoryOrderStatus.DECREASED
    }

    @Transactional
    fun restoreInventory(orderId: Long): InventoryOrderStatus {
        inventoryOrderRepository.saveCancelledOrLock(orderId)
        if (!inventoryOrderRepository.updateStatus(orderId, InventoryOrderStatus.DECREASED, InventoryOrderStatus.RESTORED)) {
            return inventoryOrderRepository.findStatus(orderId)
        }
        val changes = inventoryRepository.findOrderChanges(orderId)
        check(changes.isNotEmpty()) { "주문 ${orderId}의 차감 이력이 없습니다" }
        changes.forEach {
            val quantity = -it.quantityChange
            inventoryRepository.increase(it.skuId, quantity)
            inventoryRepository.saveChangeAndSoldOut(
                InventoryChange(it.skuId, orderId, InventoryChange.Reason.RESTORE, quantity),
            )
        }
        return InventoryOrderStatus.RESTORED
    }
}
