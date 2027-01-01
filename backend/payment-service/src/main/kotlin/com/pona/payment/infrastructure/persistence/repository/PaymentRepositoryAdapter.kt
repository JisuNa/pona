package com.pona.payment.infrastructure.persistence.repository

import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.repository.PaymentRepository
import com.pona.payment.infrastructure.persistence.entity.PaymentEntity
import org.springframework.stereotype.Repository

@Repository
class PaymentRepositoryAdapter(
    private val paymentJpaRepository: PaymentJpaRepository,
) : PaymentRepository {
    override fun save(payment: Payment): Payment = paymentJpaRepository.save(PaymentEntity.from(payment)).toDomain()
}
