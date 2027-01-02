package com.pona.order.interfaces.web.response

import com.pona.order.domain.model.OrderStatus

data class PaymentStartResponse(
    val status: OrderStatus,
)
