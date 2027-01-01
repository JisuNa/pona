package com.pona.order

import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.ErrorCode
import com.pona.order.domain.model.OrderPayment
import com.pona.order.domain.model.OrderStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.Instant

class OrderPaymentTest {
    private val payment =
        OrderPayment(1, OrderStatus.PENDING_PAYMENT, null, Instant.parse("2027-03-01T00:00:00.000001Z"))

    @Test
    fun `기한 직전에는 승인을 시작한다`() {
        assertEquals(
            payment.copy(status = OrderStatus.CONFIRMING, paymentId = 71),
            payment.start(71, payment.paymentExpiresAt.minusNanos(1)),
        )
    }

    @ParameterizedTest
    @ValueSource(longs = [0, 1])
    fun `기한 정각과 직후에는 승인을 거절한다`(nanosAfter: Long) {
        val exception = assertThrows<BaseException> { payment.start(71, payment.paymentExpiresAt.plusNanos(nanosAfter)) }

        assertEquals(ErrorCode.PAYMENT_START_REJECTED, exception.errorCode)
    }
}
