package com.pona.order.domain.repository

import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.vo.IdempotencyKey

interface OrderRepository {
    fun findByIdempotencyKey(memberId: Long, idempotencyKey: IdempotencyKey): OrderDetail?

    fun save(order: Order): OrderSummary

    fun updateStatus(id: Long, from: OrderStatus, to: OrderStatus): Boolean
}
