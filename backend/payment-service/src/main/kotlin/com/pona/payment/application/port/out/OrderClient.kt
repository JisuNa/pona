package com.pona.payment.application.port.out

import com.pona.payment.domain.model.Order

interface OrderClient {
    fun getOrder(memberId: Long, orderId: Long): Order
}
