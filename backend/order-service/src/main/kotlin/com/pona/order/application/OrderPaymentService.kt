package com.pona.order.application

import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.ErrorCode
import com.pona.order.domain.model.OrderPayment
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.PaymentResult
import com.pona.order.domain.repository.OrderRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class OrderPaymentService(
    private val orderRepository: OrderRepository,
) {
    @Transactional
    fun startPayment(orderId: Long, paymentId: Long): OrderStatus {
        val current = lockPayment(orderId)
        val started = current.start(paymentId, Instant.now())
        if (started != current) orderRepository.updatePayment(started)
        return started.status
    }

    @Transactional
    fun applyPaymentResult(orderId: Long, paymentId: Long, result: PaymentResult) {
        val current = lockPayment(orderId)
        val applied = try {
            current.applyResult(paymentId, result)
        } catch (e: BaseException) {
            log.error(
                "결제 결과가 주문과 충돌합니다. 주문 ID: {}, 요청한 결제 ID: {}, 저장된 결제 ID: {}, 주문 상태: {}",
                orderId, paymentId, current.paymentId, current.status,
            )
            throw e
        }
        if (applied != current) orderRepository.updatePayment(applied)
    }

    private fun lockPayment(orderId: Long): OrderPayment =
        orderRepository.findPaymentForUpdate(orderId) ?: throw BaseException(ErrorCode.ORDER_NOT_FOUND)

    private companion object {
        val log = LoggerFactory.getLogger(OrderPaymentService::class.java)
    }
}
