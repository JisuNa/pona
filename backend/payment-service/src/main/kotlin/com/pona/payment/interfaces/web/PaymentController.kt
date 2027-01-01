package com.pona.payment.interfaces.web

import com.pona.payment.application.PaymentService
import com.pona.payment.domain.exception.requireInput
import com.pona.payment.interfaces.web.request.PaymentAddRequest
import com.pona.payment.interfaces.web.response.PreparedPaymentResponse
import com.pona.payment.interfaces.web.response.common.SingleResponse
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/payments")
class PaymentController(
    private val paymentService: PaymentService,
) {
    @PostMapping
    fun addPayment(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @RequestBody request: PaymentAddRequest,
    ): SingleResponse<PreparedPaymentResponse> {
        requireInput(memberId >= 1, "$MEMBER_ID_HEADER 값은 1 이상이어야 합니다")
        requireInput(request.orderId >= 1, "orderId 값은 1 이상이어야 합니다")
        return SingleResponse(PreparedPaymentResponse.from(paymentService.addPayment(memberId, request.orderId)))
    }

    private companion object {
        const val MEMBER_ID_HEADER = "X-Member-Id"
    }
}
