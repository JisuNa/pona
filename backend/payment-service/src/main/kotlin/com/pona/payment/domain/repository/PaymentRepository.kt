package com.pona.payment.domain.repository

import com.pona.payment.domain.model.Payment

interface PaymentRepository {
    fun save(payment: Payment): Payment
}
