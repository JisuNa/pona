package com.pona.payment.domain.model

enum class PaymentStatus {
    READY,
    CONFIRMING,
    DONE,
    FAILED,
    NEEDS_REVIEW,
}
