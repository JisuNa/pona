package com.pona.payment.infrastructure.client

import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.model.PaymentConfirmResult
import java.time.OffsetDateTime

data class TossPaymentResponse(
    val status: String?,
    val currency: String?,
    val paymentKey: String?,
    val orderId: String?,
    val totalAmount: Long?,
    val approvedAt: OffsetDateTime?,
    val lastTransactionKey: String?,
) {
    fun toApproved(payment: Payment): PaymentConfirmResult.Approved? {
        val matches = status == "DONE" &&
            currency == "KRW" &&
            paymentKey == payment.pgPaymentKey &&
            orderId == payment.pgOrderId.toString() &&
            totalAmount == payment.amount
        if (!matches || approvedAt == null || lastTransactionKey.isNullOrBlank()) return null
        return PaymentConfirmResult.Approved(lastTransactionKey, approvedAt.toInstant())
    }
}
