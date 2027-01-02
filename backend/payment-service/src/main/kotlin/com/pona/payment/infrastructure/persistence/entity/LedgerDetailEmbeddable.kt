package com.pona.payment.infrastructure.persistence.entity

import com.pona.payment.domain.model.LedgerTransaction
import jakarta.persistence.Embeddable
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

@Embeddable
class LedgerDetailEmbeddable(
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    val account: LedgerTransaction.Account,
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    val direction: LedgerTransaction.Direction,
    val amount: Long,
)
