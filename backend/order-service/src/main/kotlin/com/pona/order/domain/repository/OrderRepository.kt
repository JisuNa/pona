package com.pona.order.domain.repository

import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderListItem
import com.pona.order.domain.model.OrderPayment
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.model.PageResult
import com.pona.order.domain.model.StockItem
import com.pona.order.domain.vo.IdempotencyKey
import java.time.Instant

interface OrderRepository {
    fun findAll(memberId: Long, from: Instant?, until: Instant?, query: PageQuery): PageResult<OrderListItem>

    fun findById(memberId: Long, id: Long): OrderDetail?

    fun findByIdempotencyKey(memberId: Long, idempotencyKey: IdempotencyKey): OrderDetail?

    fun findPaymentForUpdate(id: Long): OrderPayment?

    fun findStockItems(id: Long): List<StockItem>

    fun findExpiredIds(now: Instant, limit: Long): List<Long>

    fun findRetryableIds(status: OrderStatus, expiresAfter: Instant?, limit: Long): List<Long>

    fun save(order: Order): OrderSummary

    fun updateStatus(id: Long, from: OrderStatus, to: OrderStatus, expiresAfter: Instant?): Boolean

    fun updatePayment(payment: OrderPayment)

    fun updateExpiredToRestorePending(id: Long, now: Instant): Boolean

    fun claimRetry(id: Long, status: OrderStatus, expiresAfter: Instant?): Boolean
}
