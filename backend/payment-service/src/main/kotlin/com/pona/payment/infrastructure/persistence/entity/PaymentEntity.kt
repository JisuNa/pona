package com.pona.payment.infrastructure.persistence.entity

import com.pona.payment.domain.model.Payment
import com.pona.payment.domain.model.PaymentStatus
import com.pona.payment.domain.model.PgProvider
import com.pona.payment.domain.vo.MemberId
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "payment")
class PaymentEntity(
    val orderId: Long,
    val memberId: Long,
    @Enumerated(EnumType.STRING)
    val pgProvider: PgProvider,
    val pgOrderId: String,
    val amount: Long,
    @Enumerated(EnumType.STRING)
    val status: PaymentStatus,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    var pgPaymentKey: String? = null
        protected set

    var failureCode: String? = null
        protected set

    var approvedAt: Instant? = null
        protected set

    fun toDomain(): Payment = Payment(
        id,
        orderId,
        MemberId(memberId),
        pgProvider,
        UUID.fromString(pgOrderId),
        amount,
        status,
        pgPaymentKey,
        failureCode,
    )

    companion object {
        fun from(payment: Payment): PaymentEntity = PaymentEntity(
            payment.orderId,
            payment.memberId.value,
            payment.pgProvider,
            payment.pgOrderId.toString(),
            payment.amount,
            payment.status,
        )
    }
}
