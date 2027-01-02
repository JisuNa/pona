package com.pona.payment.domain.model

import com.pona.payment.domain.vo.MemberId
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

data class Payment(
    val id: Long?,
    val orderId: Long,
    val memberId: MemberId,
    val pgProvider: PgProvider,
    val pgOrderId: UUID,
    val amount: Long,
    val status: PaymentStatus,
    val pgPaymentKey: String? = null,
    val failureCode: String? = null,
) {
    companion object {
        @OptIn(ExperimentalUuidApi::class)
        fun of(orderId: Long, memberId: MemberId, amount: Long): Payment =
            Payment(null, orderId, memberId, PgProvider.TOSS, Uuid.generateV7().toJavaUuid(), amount, PaymentStatus.READY)
    }
}
