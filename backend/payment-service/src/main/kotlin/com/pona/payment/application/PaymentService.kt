package com.pona.payment.application

import com.pona.payment.application.port.out.OrderClient
import com.pona.payment.domain.exception.BaseException
import com.pona.payment.domain.exception.ErrorCode
import com.pona.payment.domain.model.OrderStatus
import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.model.PreparedPayment
import com.pona.payment.domain.repository.PaymentRepository
import com.pona.payment.domain.vo.MemberId
import org.springframework.stereotype.Service

@Service
class PaymentService(
    private val orderClient: OrderClient,
    private val paymentRepository: PaymentRepository,
) {
    fun addPayment(memberId: MemberId, orderId: Long): PreparedPayment {
        val order = orderClient.getOrder(memberId, orderId)
        if (order.status != OrderStatus.PENDING_PAYMENT) throw BaseException(ErrorCode.ORDER_NOT_PAYABLE)
        val payment = paymentRepository.save(Payment.of(orderId, memberId, order.totalAmount))
        return PreparedPayment(payment, order.displayName())
    }
}
