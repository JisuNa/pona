package com.pona.payment.interfaces.web

import com.pona.payment.application.PaymentConfirmService
import com.pona.payment.application.PaymentService
import com.pona.payment.domain.exception.requireInput
import com.pona.payment.interfaces.web.request.PaymentAddRequest
import com.pona.payment.interfaces.web.request.PaymentConfirmRequest
import com.pona.payment.interfaces.web.response.PaymentConfirmResponse
import com.pona.payment.interfaces.web.response.PreparedPaymentResponse
import com.pona.payment.interfaces.web.response.common.SingleResponse
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/payments")
class PaymentController(
    private val paymentService: PaymentService,
    private val paymentConfirmService: PaymentConfirmService,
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

    @PostMapping("/{pgOrderId}/confirm")
    fun confirmPayment(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @PathVariable pgOrderId: UUID,
        @RequestBody request: PaymentConfirmRequest,
    ): SingleResponse<PaymentConfirmResponse> {
        requireInput(memberId >= 1, "$MEMBER_ID_HEADER 값은 1 이상이어야 합니다")
        requireInput(
            request.paymentKey.isNotBlank() && request.paymentKey.length <= MAX_PAYMENT_KEY_LENGTH,
            "paymentKey 값은 1자 이상 ${MAX_PAYMENT_KEY_LENGTH}자 이하여야 합니다",
        )
        requireInput(request.amount >= 1, "amount 값은 1 이상이어야 합니다")
        val payment = paymentConfirmService.confirmPayment(memberId, pgOrderId, request.paymentKey, request.amount)
        return SingleResponse(PaymentConfirmResponse.from(payment))
    }

    private companion object {
        const val MAX_PAYMENT_KEY_LENGTH = 200
        const val MEMBER_ID_HEADER = "X-Member-Id"
    }
}
