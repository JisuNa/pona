package com.pona.payment.interfaces.web.response

import com.pona.payment.domain.model.PreparedPayment

data class PreparedPaymentResponse(
    val pgOrderId: String,
    val amount: Long,
    val orderName: String,
) {
    companion object {
        fun from(preparedPayment: PreparedPayment): PreparedPaymentResponse = PreparedPaymentResponse(
            preparedPayment.payment.pgOrderId.toString(),
            preparedPayment.payment.amount,
            preparedPayment.orderName,
        )
    }
}
