package com.pona.payment.domain.model

sealed interface PaymentStartResult {
    data object Started : PaymentStartResult

    data class Rejected(val failureCode: String) : PaymentStartResult

    data object Unknown : PaymentStartResult
}
