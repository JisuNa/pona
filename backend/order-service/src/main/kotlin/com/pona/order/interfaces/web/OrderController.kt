package com.pona.order.interfaces.web

import com.pona.order.application.OrderService
import com.pona.order.domain.exception.requireInput
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.vo.IdempotencyKey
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

@RestController
@RequestMapping("/orders")
class OrderController(
    private val orderService: OrderService,
) {
    @PostMapping
    fun addOrder(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @RequestHeader(IDEMPOTENCY_KEY_HEADER) idempotencyKey: String,
        @RequestBody request: OrderCreateRequest,
    ): SingleResponse<OrderSummaryResponse> {
        requireMemberId(memberId)
        val order = orderService.addOrder(memberId, IdempotencyKey.of(idempotencyKey), request.toDomain())
        return SingleResponse(OrderSummaryResponse.from(order))
    }

    @GetMapping
    fun getOrders(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @RequestParam @DateTimeFormat(pattern = DATE_PATTERN) from: LocalDate?,
        @RequestParam @DateTimeFormat(pattern = DATE_PATTERN) to: LocalDate?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): SingleResponse<PageResponse<OrderListItemResponse>> {
        requireMemberId(memberId)
        requireInput(listOfNotNull(from, to).all { it.year in MIN_YEAR..MAX_YEAR }, "주문일은 1000~9999년이어야 합니다")
        requireInput(from == null || to == null || from <= to, "from은 to보다 늦을 수 없습니다")
        return SingleResponse(
            PageResponse.from(orderService.getOrders(memberId, from, to, PageQuery(page, size))) { OrderListItemResponse.from(it) },
        )
    }

    @GetMapping("/{orderId}")
    fun getOrder(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @PathVariable orderId: Long,
    ): SingleResponse<OrderDetailResponse> {
        requireMemberId(memberId)
        return SingleResponse(OrderDetailResponse.from(orderService.getOrder(memberId, orderId)))
    }

    private fun requireMemberId(memberId: Long) =
        requireInput(memberId >= 1, "$MEMBER_ID_HEADER 값은 1 이상이어야 합니다")

    private companion object {
        const val MEMBER_ID_HEADER = "X-Member-Id"
        const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
        const val DATE_PATTERN = "uuuu-MM-dd"
        const val MIN_YEAR = 1000
        const val MAX_YEAR = 9999
    }
}
