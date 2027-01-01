package com.pona.order.domain.model

import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.ErrorCode
import java.time.Instant

data class OrderPayment(
    val orderId: Long,
    val status: OrderStatus,
    val paymentId: Long?,
    val paymentExpiresAt: Instant,
) {
    fun start(paymentId: Long, now: Instant): OrderPayment = when {
        status == OrderStatus.PENDING_PAYMENT && now < paymentExpiresAt ->
            copy(status = OrderStatus.CONFIRMING, paymentId = paymentId)
        status == OrderStatus.CONFIRMING && this.paymentId == paymentId -> this
        status == OrderStatus.CONFIRMING -> throw BaseException(ErrorCode.PAYMENT_START_RETRY)
        else -> throw BaseException(ErrorCode.PAYMENT_START_REJECTED)
    }

    fun applyResult(paymentId: Long, result: PaymentResult): OrderPayment {
        val confirming = status == OrderStatus.CONFIRMING && this.paymentId == paymentId
        val paid = status == OrderStatus.PAID && this.paymentId == paymentId
        return when (result) {
            PaymentResult.DONE -> when {
                confirming -> copy(status = OrderStatus.PAID)
                paid -> this
                else -> throw BaseException(ErrorCode.PAYMENT_RESULT_CONFLICT)
            }
            PaymentResult.FAILED -> when {
                confirming -> copy(status = OrderStatus.PENDING_PAYMENT, paymentId = null)
                paid -> throw BaseException(ErrorCode.PAYMENT_RESULT_CONFLICT)
                else -> this
            }
        }
    }
}
