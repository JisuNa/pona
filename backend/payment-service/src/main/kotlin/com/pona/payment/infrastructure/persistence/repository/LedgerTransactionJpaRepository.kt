package com.pona.payment.infrastructure.persistence.repository

import com.pona.payment.infrastructure.persistence.entity.LedgerTransactionEntity
import org.springframework.data.jpa.repository.JpaRepository

interface LedgerTransactionJpaRepository : JpaRepository<LedgerTransactionEntity, Long>
