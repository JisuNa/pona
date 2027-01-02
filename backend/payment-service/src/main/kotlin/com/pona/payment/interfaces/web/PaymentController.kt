package com.pona.payment.interfaces.web

import com.pona.payment.application.PaymentConfirmService
import com.pona.payment.application.PaymentService
import com.pona.payment.domain.vo.MemberId
import com.pona.payment.interfaces.web.request.PaymentAddRequest
import com.pona.payment.interfaces.web.request.PaymentConfirmRequest
import com.pona.payment.interfaces.web.response.PaymentConfirmResponse
import com.pona.payment.interfaces.web.response.PreparedPaymentResponse
import com.pona.payment.interfaces.web.response.common.SingleResponse
import jakarta.validation.Valid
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
        @Valid @RequestBody request: PaymentAddRequest,
    ): SingleResponse<PreparedPaymentResponse> {
        val preparedPayment = paymentService.addPayment(MemberId(memberId), request.orderId)
        return SingleResponse(PreparedPaymentResponse.from(preparedPayment))
    }

    @PostMapping("/{pgOrderId}/confirm")
    fun confirmPayment(
        @RequestHeader(MEMBER_ID_HEADER) memberId: Long,
        @PathVariable pgOrderId: UUID,
        @Valid @RequestBody request: PaymentConfirmRequest,
    ): SingleResponse<PaymentConfirmResponse> {
        val payment =
            paymentConfirmService.confirmPayment(MemberId(memberId), pgOrderId, request.paymentKey, request.amount)
        return SingleResponse(PaymentConfirmResponse.from(payment))
    }

    private companion object {
        const val MEMBER_ID_HEADER = "X-Member-Id"
    }
}
