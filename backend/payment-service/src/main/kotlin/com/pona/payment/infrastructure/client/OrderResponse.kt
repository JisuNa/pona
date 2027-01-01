package com.pona.payment.infrastructure.client

import com.pona.payment.domain.model.Order

data class OrderResponse(
    val data: Order,
)
