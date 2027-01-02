package com.pona.payment.application.port.out

import com.pona.payment.domain.model.Order
import com.pona.payment.domain.model.PaymentStartResult
import com.pona.payment.domain.model.PaymentStatus
import com.pona.payment.domain.vo.MemberId

interface OrderClient {
    fun getOrder(memberId: MemberId, orderId: Long): Order

    fun startPayment(orderId: Long, paymentId: Long): PaymentStartResult

    fun applyPaymentResult(orderId: Long, paymentId: Long, status: PaymentStatus)
}
