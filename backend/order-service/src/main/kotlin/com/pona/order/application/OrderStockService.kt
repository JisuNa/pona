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
    private val orderRepository: OrderRepository,
    private val inventoryClient: InventoryClient,
) {
    fun decreaseStock(orderId: Long, items: List<StockItem>): OrderStatus? {
        val status = when (inventoryClient.decreaseStock(orderId, items)) {
            InventoryResult.DECREASED -> OrderStatus.PENDING_PAYMENT
            InventoryResult.REJECTED -> OrderStatus.STOCK_REJECTED
            InventoryResult.RESTORED, InventoryResult.CANCELLED, InventoryResult.UNKNOWN -> return null
        }
        return status.takeIf { orderRepository.updateStatus(orderId, OrderStatus.STOCK_PENDING, it, Instant.now()) }
    }

    fun expireOrders() = processEach(orderRepository.findExpiredIds(Instant.now(), BATCH_SIZE)) {
        if (orderRepository.updateExpiredToRestorePending(it, Instant.now())) restoreStock(it)
    }

    fun retryStockDecreases() =
        processEach(orderRepository.findRetryableIds(OrderStatus.STOCK_PENDING, Instant.now(), BATCH_SIZE)) {
            if (orderRepository.claimRetry(it, OrderStatus.STOCK_PENDING, Instant.now())) {
                decreaseStock(it, orderRepository.findStockItems(it))
            }
        }

    fun retryStockRestores() =
        processEach(orderRepository.findRetryableIds(OrderStatus.RESTORE_PENDING, null, BATCH_SIZE)) {
            if (orderRepository.claimRetry(it, OrderStatus.RESTORE_PENDING, null)) restoreStock(it)
        }

    private fun restoreStock(orderId: Long) {
        when (inventoryClient.restoreStock(orderId)) {
            InventoryResult.RESTORED, InventoryResult.CANCELLED, InventoryResult.REJECTED ->
                orderRepository.updateStatus(orderId, OrderStatus.RESTORE_PENDING, OrderStatus.EXPIRED, null)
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
