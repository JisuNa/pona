package com.pona.order.application

import com.pona.order.application.port.out.InventoryClient
import com.pona.order.application.port.out.InventoryResult
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.StockItem
import com.pona.order.domain.repository.OrderRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class OrderStockService(
    private val orders: OrderRepository,
    private val inventories: InventoryClient,
) {
    fun decreaseStock(orderId: Long, items: List<StockItem>): OrderStatus? {
        val status = when (inventories.decreaseStock(orderId, items)) {
            InventoryResult.DECREASED -> OrderStatus.PENDING_PAYMENT
            InventoryResult.REJECTED -> OrderStatus.STOCK_REJECTED
            InventoryResult.RESTORED, InventoryResult.CANCELLED, InventoryResult.UNKNOWN -> return null
        }
        return status.takeIf { orders.updateStatus(orderId, OrderStatus.STOCK_PENDING, it, Instant.now()) }
    }

    fun expireOrders() = processEach(orders.findExpiredIds(Instant.now(), BATCH_SIZE)) {
        if (orders.updateExpiredToRestorePending(it, Instant.now())) restoreStock(it)
    }

    fun retryStockDecreases() =
        processEach(orders.findRetryableIds(OrderStatus.STOCK_PENDING, Instant.now(), BATCH_SIZE)) {
            if (orders.claimRetry(it, OrderStatus.STOCK_PENDING, Instant.now())) {
                decreaseStock(it, orders.findStockItems(it))
            }
        }

    fun retryStockRestores() = processEach(orders.findRetryableIds(OrderStatus.RESTORE_PENDING, null, BATCH_SIZE)) {
        if (orders.claimRetry(it, OrderStatus.RESTORE_PENDING, null)) restoreStock(it)
    }

    private fun restoreStock(orderId: Long) {
        when (inventories.restoreStock(orderId)) {
            InventoryResult.RESTORED, InventoryResult.CANCELLED, InventoryResult.REJECTED ->
                orders.updateStatus(orderId, OrderStatus.RESTORE_PENDING, OrderStatus.EXPIRED, null)
            InventoryResult.DECREASED, InventoryResult.UNKNOWN -> Unit
        }
    }

    private fun processEach(orderIds: List<Long>, process: (Long) -> Unit) = orderIds.forEach {
        try {
            process(it)
        } catch (e: Exception) {
            log.error("주문 {}의 재고를 처리하지 못했습니다", it, e)
        }
    }

    private companion object {
        const val BATCH_SIZE = 20L
        val log = LoggerFactory.getLogger(OrderStockService::class.java)
    }
}
