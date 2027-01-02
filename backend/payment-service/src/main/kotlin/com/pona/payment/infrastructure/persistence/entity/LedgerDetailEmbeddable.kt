package com.pona.payment.infrastructure.persistence.entity

import com.pona.payment.domain.model.LedgerTransaction
import jakarta.persistence.Embeddable
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated

@Embeddable
class LedgerDetailEmbeddable(
    @Enumerated(EnumType.STRING)
    val account: LedgerTransaction.Account,
    @Enumerated(EnumType.STRING)
    val direction: LedgerTransaction.Direction,
    val amount: Long,
)
