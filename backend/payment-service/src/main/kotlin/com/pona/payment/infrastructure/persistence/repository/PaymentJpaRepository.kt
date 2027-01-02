package com.pona.payment.infrastructure.persistence.repository

import com.pona.payment.infrastructure.persistence.entity.PaymentEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface PaymentJpaRepository : JpaRepository<PaymentEntity, Long> {
    fun findByPgOrderId(pgOrderId: String): PaymentEntity?

    @Modifying
    @Query(
        """
        UPDATE PaymentEntity p SET p.status = CONFIRMING, p.pgPaymentKey = :pgPaymentKey
        WHERE p.pgOrderId = :pgOrderId AND p.status = READY
        """,
    )
    fun updateToConfirming(pgOrderId: String, pgPaymentKey: String): Int

    @Modifying
    @Query(
        """
        UPDATE PaymentEntity p SET p.status = FAILED, p.failureCode = :failureCode
        WHERE p.pgOrderId = :pgOrderId AND p.status = CONFIRMING
        """,
    )
    fun updateToFailed(pgOrderId: String, failureCode: String): Int

    @Modifying
    @Query(
        """
        UPDATE PaymentEntity p SET p.status = DONE, p.approvedAt = :approvedAt
        WHERE p.id = :id AND p.status = CONFIRMING
        """,
    )
    fun updateToDone(id: Long, approvedAt: Instant): Int
}
