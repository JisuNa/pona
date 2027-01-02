package com.pona.payment.infrastructure.persistence.repository

import com.pona.payment.domain.exception.BaseException
import com.pona.payment.domain.exception.ErrorCode
import com.pona.payment.domain.model.LedgerTransaction
import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.repository.PaymentRepository
import com.pona.payment.infrastructure.persistence.entity.LedgerTransactionEntity
import com.pona.payment.infrastructure.persistence.entity.PaymentEntity
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class PaymentRepositoryAdapter(
    private val paymentJpaRepository: PaymentJpaRepository,
    private val ledgerTransactionJpaRepository: LedgerTransactionJpaRepository,
) : PaymentRepository {
    override fun save(payment: Payment): Payment = paymentJpaRepository.save(PaymentEntity.from(payment)).toDomain()

    override fun findByPgOrderId(pgOrderId: UUID): Payment? =
        paymentJpaRepository.findByPgOrderId(pgOrderId.toString())?.toDomain()

    @Transactional
    override fun updateToConfirming(pgOrderId: UUID, pgPaymentKey: String): Boolean = try {
        paymentJpaRepository.updateToConfirming(pgOrderId.toString(), pgPaymentKey) == 1
    } catch (e: DataIntegrityViolationException) {
        val constraintName = (e.cause as? ConstraintViolationException)?.constraintName?.substringAfterLast('.')
        throw when (constraintName) {
            PAYMENT_KEY_CONSTRAINT -> BaseException(ErrorCode.PAYMENT_KEY_CONFLICT)
            ACTIVE_ORDER_CONSTRAINT -> BaseException(ErrorCode.PAYMENT_IN_PROGRESS)
            else -> e
        }
    }

    @Transactional
    override fun updateToFailed(pgOrderId: UUID, failureCode: String) {
        paymentJpaRepository.updateToFailed(pgOrderId.toString(), failureCode)
    }

    @Transactional
    override fun saveApproval(transaction: LedgerTransaction) {
        if (paymentJpaRepository.updateToDone(transaction.paymentId, transaction.transactedAt) == 1) {
            ledgerTransactionJpaRepository.save(LedgerTransactionEntity.from(transaction))
        }
    }

    private companion object {
        const val PAYMENT_KEY_CONSTRAINT = "uk_payment_pg_payment_key"
        const val ACTIVE_ORDER_CONSTRAINT = "uk_payment_active_order_id"
    }
}
