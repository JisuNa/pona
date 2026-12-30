package com.pona.order.application

import com.pona.order.application.port.out.ProductClient
import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.DuplicateOrderException
import com.pona.order.domain.exception.ErrorCode
import com.pona.order.domain.model.NewOrder
import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderListItem
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.model.PageResult
import com.pona.order.domain.model.StockItem
import com.pona.order.domain.repository.OrderRepository
import com.pona.order.domain.vo.IdempotencyKey
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
class OrderService(
    private val orderRepository: OrderRepository,
    private val productClient: ProductClient,
    private val orderStockService: OrderStockService,
) {
    fun addOrder(memberId: Long, idempotencyKey: IdempotencyKey, order: NewOrder): OrderSummary {
        getExistingOrder(memberId, idempotencyKey, order)?.let { return it }
        val skus = productClient.getSkus(order.items.map { it.skuId })
        val saved = try {
            orderRepository.save(Order.of(memberId, idempotencyKey, order, skus, Instant.now()))
        } catch (e: DuplicateOrderException) {
            return getExistingOrder(memberId, idempotencyKey, order) ?: throw e
        }
        val status = orderStockService.decreaseStock(saved.id, order.items.map { StockItem(it.skuId, it.quantity) })
            ?: return getOrder(memberId, saved.id).summary
        return saved.copy(status = status)
    }

    fun getOrders(memberId: Long, from: LocalDate?, to: LocalDate?, query: PageQuery): PageResult<OrderListItem> {
        val result = orderRepository.findAll(
            memberId,
            from?.atStartOfDay(ORDER_DATE_ZONE)?.toInstant(),
            to?.plusDays(1)?.atStartOfDay(ORDER_DATE_ZONE)?.toInstant(),
            query,
        )
        val now = Instant.now()
        return result.copy(items = result.items.map { it.copy(summary = it.summary.asOf(now)) })
    }

    fun getOrder(memberId: Long, orderId: Long): OrderDetail {
        val order = orderRepository.findById(memberId, orderId) ?: throw BaseException(ErrorCode.ORDER_NOT_FOUND)
        return order.copy(summary = order.summary.asOf(Instant.now()))
    }

    private fun getExistingOrder(memberId: Long, idempotencyKey: IdempotencyKey, order: NewOrder): OrderSummary? {
        val existing = orderRepository.findByIdempotencyKey(memberId, idempotencyKey) ?: return null
        if (!order.hasSameContent(existing)) throw BaseException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT)
        return existing.summary.asOf(Instant.now())
    }

    private companion object {
        val ORDER_DATE_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
