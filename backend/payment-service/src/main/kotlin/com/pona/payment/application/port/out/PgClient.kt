package com.pona.payment.application.port.out

import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.model.PaymentConfirmResult

interface PgClient {
    fun confirmPayment(payment: Payment): PaymentConfirmResult
}
