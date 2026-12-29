package com.pona.order.interfaces.web

import com.pona.order.application.OrderService
import com.pona.order.domain.exception.requireInput
import com.pona.order.domain.model.PageQuery
import com.pona.order.interfaces.web.request.OrderCreateRequest
import com.pona.order.interfaces.web.response.OrderDetailResponse
import com.pona.order.interfaces.web.response.OrderListItemResponse
import com.pona.order.interfaces.web.response.OrderSummaryResponse
import com.pona.order.interfaces.web.response.PageResponse
import com.pona.order.interfaces.web.response.common.SingleResponse
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/orders")
class OrderController(
    private val orders: OrderService,
) {
    @PostMapping
    fun addOrder(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @RequestHeader(IDEMPOTENCY_KEY_HEADER) idempotencyKey: String,
        @RequestBody request: OrderCreateRequest,
    ): SingleResponse<OrderSummaryResponse> {
        requireInput(UUID_FORMAT.matches(idempotencyKey), "$IDEMPOTENCY_KEY_HEADER 헤더는 UUID 형식이어야 합니다")
        val order = orders.addOrder(memberId, UUID.fromString(idempotencyKey), request.toDomain())
        return SingleResponse(OrderSummaryResponse.from(order))
    }

    @GetMapping
    fun getOrders(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<PageResponse<OrderListItemResponse>> {
        requireInput(from == null || to == null || from <= to, "from은 to보다 늦을 수 없습니다")
        return SingleResponse(
            PageResponse.from(orders.getOrders(memberId, from, to, PageQuery(page, size))) { OrderListItemResponse.from(it) },
        )
    }

    @GetMapping("/{orderId}")
    fun getOrder(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @PathVariable orderId: Long,
    ): SingleResponse<OrderDetailResponse> =
        SingleResponse(OrderDetailResponse.from(orders.getOrder(memberId, orderId)))

    private companion object {
        const val MEMBER_ID_HEADER = "X-Member-Id"
        const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
        val UUID_FORMAT = Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")
    }
}
