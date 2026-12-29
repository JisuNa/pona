package com.pona.order.infrastructure.client

import com.pona.order.application.port.out.ProductClient
import com.pona.order.application.port.out.StockDeductionResult
import com.pona.order.domain.model.NewOrder
import com.pona.order.domain.model.OrderableSku
import org.springframework.stereotype.Component

@Component
class MockProductClient : ProductClient {
    override fun getSkus(skuIds: List<Long>): List<OrderableSku> = skuIds.map {
        OrderableSku(
            skuId = it,
            onSale = true,
            skuCode = "MOCK-$it",
            productId = it,
            productName = "테스트 상품 $it",
            productImageUrl = null,
            brandId = 1,
            brandName = "포나",
            selectedOptions = emptyList(),
            unitPrice = 18000,
        )
    }

    override fun deductStock(orderId: Long, items: List<NewOrder.Item>): StockDeductionResult =
        StockDeductionResult.DEDUCTED
}
