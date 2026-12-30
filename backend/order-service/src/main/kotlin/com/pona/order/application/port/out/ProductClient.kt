package com.pona.order.application.port.out

import com.pona.order.domain.model.OrderableSku

interface ProductClient {
    fun getSkus(skuIds: List<Long>): List<OrderableSku>
}
