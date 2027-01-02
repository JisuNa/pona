package com.pona.payment.domain.model

import java.time.Instant

data class LedgerTransaction(
    val paymentId: Long,
    val type: Type,
    val pgProvider: PgProvider,
    val pgTransactionKey: String,
    val transactedAt: Instant,
    val details: List<Detail>,
) {
    enum class Type {
        APPROVAL,
    }

    data class Detail(
        val account: Account,
        val direction: Direction,
        val amount: Long,
    )

    enum class Account {
        TOSS_RECEIVABLE,
        ADVANCE_RECEIVED,
    }

    enum class Direction {
        DEBIT,
        CREDIT,
    }

    companion object {
        fun approvalOf(payment: Payment, approved: PaymentConfirmResult.Approved): LedgerTransaction = LedgerTransaction(
            checkNotNull(payment.id),
            Type.APPROVAL,
            payment.pgProvider,
            approved.transactionKey,
            approved.approvedAt,
            listOf(
                Detail(Account.TOSS_RECEIVABLE, Direction.DEBIT, payment.amount),
                Detail(Account.ADVANCE_RECEIVED, Direction.CREDIT, payment.amount),
            ),
        )
    }
}
