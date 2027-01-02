package com.pona.payment.infrastructure.client

import com.pona.payment.domain.model.OrderStatus

data class OrderStartResponse(
    val data: Data,
) {
    data class Data(
        val status: OrderStatus,
    )
}
