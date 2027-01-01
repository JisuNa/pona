package com.pona.payment.infrastructure.persistence.repository

import com.pona.payment.infrastructure.persistence.entity.PaymentEntity
import org.springframework.data.jpa.repository.JpaRepository

interface PaymentJpaRepository : JpaRepository<PaymentEntity, Long>
