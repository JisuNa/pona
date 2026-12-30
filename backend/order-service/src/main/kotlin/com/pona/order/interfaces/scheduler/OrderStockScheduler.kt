package com.pona.order.interfaces.scheduler

import com.pona.order.application.OrderStockService
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class OrderStockScheduler(
    private val orderStockService: OrderStockService,
) {
    @Scheduled(fixedDelay = 5000)
    fun processOrderStocks() {
        orderStockService.expireOrders()
        orderStockService.retryStockDecreases()
        orderStockService.retryStockRestores()
    }
}
