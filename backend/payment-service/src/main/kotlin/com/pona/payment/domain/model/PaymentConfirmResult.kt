package com.pona.payment.domain.model

import java.time.Instant

sealed interface PaymentConfirmResult {
    data class Approved(val transactionKey: String, val approvedAt: Instant) : PaymentConfirmResult

    data class Rejected(val failureCode: String) : PaymentConfirmResult

    data object Unknown : PaymentConfirmResult
}
