package com.pona.order.application

import com.pona.order.application.port.out.ProductClient
import com.pona.order.application.port.out.StockDeductionResult
import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.DuplicateOrderException
import com.pona.order.domain.exception.ErrorCode
import com.pona.order.domain.model.NewOrder
import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderListItem
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.model.PageResult
import com.pona.order.domain.repository.OrderRepository
import com.pona.order.domain.vo.IdempotencyKey
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDate

@Service
class OrderService(
    private val orders: OrderRepository,
    private val products: ProductClient,
) {
    fun addOrder(memberId: Long, idempotencyKey: IdempotencyKey, order: NewOrder): OrderSummary {
        getExistingOrder(memberId, idempotencyKey, order)?.let { return it }
        val skus = products.getSkus(order.items.map { it.skuId })
        val saved = try {
            orders.save(Order.of(memberId, idempotencyKey, order, skus, Instant.now()))
        } catch (e: DuplicateOrderException) {
            return getExistingOrder(memberId, idempotencyKey, order) ?: throw e
        }
        val status = when (products.deductStock(saved.id, order.items)) {
            StockDeductionResult.DEDUCTED -> OrderStatus.PENDING_PAYMENT
            StockDeductionResult.REJECTED -> OrderStatus.STOCK_REJECTED
            StockDeductionResult.UNKNOWN -> return saved
        }
        check(orders.updateStatus(saved.id, OrderStatus.STOCK_PENDING, status)) { "주문 ${saved.id}의 상태가 이미 변경되었습니다" }
        return saved.copy(status = status)
    }

    fun getOrders(memberId: Long, from: LocalDate?, to: LocalDate?, query: PageQuery): PageResult<OrderListItem> =
        TODO("주문 목록 조회 미구현")

    fun getOrder(memberId: Long, orderId: Long): OrderDetail = TODO("주문 상세 조회 미구현")

    private fun getExistingOrder(memberId: Long, idempotencyKey: IdempotencyKey, order: NewOrder): OrderSummary? {
        val existing = orders.findByIdempotencyKey(memberId, idempotencyKey) ?: return null
        if (!order.hasSameContent(existing)) throw BaseException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT)
        return existing.summary.asOf(Instant.now())
    }
}
