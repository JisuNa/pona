package com.pona.payment.interfaces.web.response

import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.model.PaymentStatus

data class PaymentConfirmResponse(
    val orderId: Long,
    val status: PaymentStatus,
    val failureCode: String?,
) {
    companion object {
        fun from(payment: Payment): PaymentConfirmResponse =
            PaymentConfirmResponse(payment.orderId, payment.status, payment.failureCode)
    }
}
