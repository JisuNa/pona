package com.pona.order.application

import com.pona.order.domain.model.NewOrder
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderListItem
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.model.PageResult
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.util.UUID

@Service
class OrderService {
    fun add(memberId: Long, idempotencyKey: UUID, order: NewOrder): OrderSummary = TODO("주문 생성 미구현")

    fun getAll(memberId: Long, from: LocalDate?, to: LocalDate?, query: PageQuery): PageResult<OrderListItem> =
        TODO("주문 목록 조회 미구현")

    fun get(memberId: Long, orderId: Long): OrderDetail = TODO("주문 상세 조회 미구현")
}
