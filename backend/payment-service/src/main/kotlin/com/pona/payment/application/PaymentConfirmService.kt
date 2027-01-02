package com.pona.payment.application

import com.pona.payment.application.port.out.OrderClient
import com.pona.payment.application.port.out.PgClient
import com.pona.payment.domain.exception.BaseException
import com.pona.payment.domain.exception.ErrorCode
import com.pona.payment.domain.model.LedgerTransaction
import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.model.PaymentConfirmResult
import com.pona.payment.domain.model.PaymentStartResult
import com.pona.payment.domain.model.PaymentStatus
import com.pona.payment.domain.repository.PaymentRepository
import com.pona.payment.domain.vo.MemberId
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class PaymentConfirmService(
    private val orderClient: OrderClient,
    private val pgClient: PgClient,
    private val paymentRepository: PaymentRepository,
) {
    fun confirmPayment(memberId: MemberId, pgOrderId: UUID, paymentKey: String, amount: Long): Payment {
        val payment = getPayment(pgOrderId)
        if (payment.memberId != memberId) throw BaseException(ErrorCode.PAYMENT_NOT_FOUND)
        if (payment.amount != amount) throw BaseException(ErrorCode.PAYMENT_AMOUNT_MISMATCH)
        if (!paymentRepository.updateToConfirming(pgOrderId, paymentKey)) {
            val current = getPayment(pgOrderId)
            if (current.pgPaymentKey != paymentKey) throw BaseException(ErrorCode.PAYMENT_KEY_CONFLICT)
            return current
        }

        val paymentId = checkNotNull(payment.id)
        val startResult = orderClient.startPayment(payment.orderId, paymentId)
        if (startResult is PaymentStartResult.Rejected) {
            paymentRepository.updateToFailed(pgOrderId, startResult.failureCode)
        }
        val started = getPayment(pgOrderId)
        if (startResult != PaymentStartResult.Started || started.status != PaymentStatus.CONFIRMING) return started

        when (val confirmResult = pgClient.confirmPayment(started)) {
            is PaymentConfirmResult.Approved ->
                paymentRepository.saveApproval(LedgerTransaction.approvalOf(started, confirmResult))
            is PaymentConfirmResult.Rejected ->
                paymentRepository.updateToFailed(pgOrderId, confirmResult.failureCode)
            PaymentConfirmResult.Unknown -> return getPayment(pgOrderId)
        }
        val confirmed = getPayment(pgOrderId)
        if (confirmed.status == PaymentStatus.DONE || confirmed.status == PaymentStatus.FAILED) {
            orderClient.applyPaymentResult(confirmed.orderId, paymentId, confirmed.status)
        }
        return confirmed
    }

    private fun getPayment(pgOrderId: UUID): Payment =
        paymentRepository.findByPgOrderId(pgOrderId) ?: throw BaseException(ErrorCode.PAYMENT_NOT_FOUND)
}
