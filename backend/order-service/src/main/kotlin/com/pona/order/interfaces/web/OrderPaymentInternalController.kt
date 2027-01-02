package com.pona.order.interfaces.web

import com.pona.order.application.OrderPaymentService
import com.pona.order.domain.exception.requireInput
import com.pona.order.interfaces.web.request.PaymentResultRequest
import com.pona.order.interfaces.web.response.PaymentStartResponse
import com.pona.order.interfaces.web.response.common.BaseResponse
import com.pona.order.interfaces.web.response.common.SingleResponse
import com.pona.order.interfaces.web.response.common.SuccessCode
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/internal/orders/{orderId}/payments/{paymentId}")
class OrderPaymentInternalController(
    private val orderPaymentService: OrderPaymentService,
) {
    @PostMapping("/start")
    fun startPayment(
        @PathVariable orderId: Long,
        @PathVariable paymentId: Long,
    ): SingleResponse<PaymentStartResponse> {
        requireIds(orderId, paymentId)
        return SingleResponse(PaymentStartResponse(orderPaymentService.startPayment(orderId, paymentId)))
    }

    @PostMapping("/result")
    fun applyPaymentResult(
        @PathVariable orderId: Long,
        @PathVariable paymentId: Long,
        @RequestBody request: PaymentResultRequest,
    ): BaseResponse {
        requireIds(orderId, paymentId)
        orderPaymentService.applyPaymentResult(orderId, paymentId, request.status)
        return BaseResponse(SuccessCode.OK)
    }

    private fun requireIds(orderId: Long, paymentId: Long) =
        requireInput(orderId >= 1 && paymentId >= 1, "주문 ID와 결제 ID는 1 이상이어야 합니다")
}
