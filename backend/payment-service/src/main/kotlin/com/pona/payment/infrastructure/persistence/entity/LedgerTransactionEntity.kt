package com.pona.payment.infrastructure.persistence.entity

import com.pona.payment.domain.model.LedgerTransaction
import com.pona.payment.domain.model.PgProvider
import jakarta.persistence.CollectionTable
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

@Entity
@Table(name = "ledger_transaction")
class LedgerTransactionEntity(
    val paymentId: Long,
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    val type: LedgerTransaction.Type,
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    val pgProvider: PgProvider,
    val pgTransactionKey: String,
    val transactedAt: Instant,
    @ElementCollection
    @CollectionTable(name = "ledger_detail", joinColumns = [JoinColumn(name = "ledger_transaction_id")])
    val details: List<LedgerDetailEmbeddable>,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    companion object {
        fun from(transaction: LedgerTransaction): LedgerTransactionEntity = LedgerTransactionEntity(
            transaction.paymentId,
            transaction.type,
            transaction.pgProvider,
            transaction.pgTransactionKey,
            transaction.transactedAt,
            transaction.details.map { LedgerDetailEmbeddable(it.account, it.direction, it.amount) },
        )
    }
}
