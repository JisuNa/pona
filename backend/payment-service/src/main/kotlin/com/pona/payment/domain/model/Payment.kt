package com.pona.payment.domain.model

import java.util.UUID

data class Payment(
    val orderId: Long,
    val memberId: Long,
    val pgProvider: PgProvider,
    val pgOrderId: UUID,
    val amount: Long,
    val status: PaymentStatus,
    val id: Long? = null,
    val pgPaymentKey: String? = null,
    val failureCode: String? = null,
) {
    companion object {
        fun of(orderId: Long, memberId: Long, amount: Long): Payment =
            Payment(orderId, memberId, PgProvider.TOSS, UUID.randomUUID(), amount, PaymentStatus.READY)
    }
}
