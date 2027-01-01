package com.pona.payment.infrastructure.persistence.repository

import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.repository.PaymentRepository
import com.pona.payment.infrastructure.persistence.entity.PaymentEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class PaymentRepositoryAdapter(
    private val entityManager: EntityManager,
) : PaymentRepository {
    @Transactional
    override fun save(payment: Payment): Payment {
        val entity = PaymentEntity.from(payment)
        entityManager.persist(entity)
        return entity.toDomain()
    }
}
