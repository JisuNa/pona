package com.pona.payment.domain.repository

import com.pona.payment.domain.model.LedgerTransaction
import com.pona.payment.domain.model.Payment
import java.util.UUID

interface PaymentRepository {
    fun save(payment: Payment): Payment

    fun findByPgOrderId(pgOrderId: UUID): Payment?

    fun updateToConfirming(pgOrderId: UUID, pgPaymentKey: String): Boolean

    fun updateToFailed(pgOrderId: UUID, failureCode: String)

    fun saveApproval(transaction: LedgerTransaction)
}
