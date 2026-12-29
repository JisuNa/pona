package com.pona.inventory.application

import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.domain.model.InitialInventories
import com.pona.inventory.domain.model.InventoryChange
import com.pona.inventory.domain.model.InventoryOrderStatus
import com.pona.inventory.domain.model.OrderItems
import com.pona.inventory.domain.repository.InventoryOrderRepository
import com.pona.inventory.domain.repository.InventoryRepository
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.resilience.annotation.Retryable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Retryable(includes = [PessimisticLockingFailureException::class], maxRetries = 2, delay = 50, jitter = 25)
class InventoryService(
    private val inventories: InventoryRepository,
    private val inventoryOrders: InventoryOrderRepository,
) {
    @Transactional
    fun addInventories(initial: InitialInventories) {
        initial.items.sortedBy { it.skuId }.forEach {
            if (inventories.saveIfAbsent(it.skuId, it.quantity)) {
                inventories.saveChangeAndSoldOut(
                    InventoryChange(it.skuId, null, InventoryChange.Reason.INITIAL, it.quantity),
                )
            } else if (inventories.findInitialQuantity(it.skuId) != it.quantity) {
                throw BaseException(ErrorCode.INITIAL_QUANTITY_CONFLICT)
            }
        }
    }

    @Transactional
    fun decreaseInventory(orderId: Long, order: OrderItems): InventoryOrderStatus {
        if (!inventoryOrders.saveDecreasedIfAbsent(orderId)) return inventoryOrders.findStatus(orderId)
        val items = order.items.sortedBy { it.skuId }
        if (!inventories.decreaseAllOrNone(items)) {
            inventoryOrders.updateStatus(orderId, InventoryOrderStatus.DECREASED, InventoryOrderStatus.REJECTED)
            return InventoryOrderStatus.REJECTED
        }
        items.forEach {
            inventories.saveChangeAndSoldOut(
                InventoryChange(it.skuId, orderId, InventoryChange.Reason.ORDER, -it.quantity),
            )
        }
        return InventoryOrderStatus.DECREASED
    }

    @Transactional
    fun restoreInventory(orderId: Long): InventoryOrderStatus {
        inventoryOrders.saveCancelledOrLock(orderId)
        if (!inventoryOrders.updateStatus(orderId, InventoryOrderStatus.DECREASED, InventoryOrderStatus.RESTORED)) {
            return inventoryOrders.findStatus(orderId)
        }
        val changes = inventories.findOrderChanges(orderId)
        check(changes.isNotEmpty()) { "주문 ${orderId}의 차감 이력이 없습니다" }
        changes.forEach {
            val quantity = -it.quantityChange
            inventories.increase(it.skuId, quantity)
            inventories.saveChangeAndSoldOut(
                InventoryChange(it.skuId, orderId, InventoryChange.Reason.RESTORE, quantity),
            )
        }
        return InventoryOrderStatus.RESTORED
    }
}
