package com.pona.order.domain.model

import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.ErrorCode
import com.pona.order.domain.vo.IdempotencyKey
import com.pona.order.domain.vo.ShippingAddress
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

data class Order(
    val memberId: Long,
    val idempotencyKey: IdempotencyKey,
    val items: List<Item>,
    val shippingAddress: ShippingAddress,
    val totalAmount: Long,
    val createdAt: Instant,
    val paymentExpiresAt: Instant,
) {
    data class Item(
        val sku: OrderableSku,
        val quantity: Int,
    )

    companion object {
        private val PAYMENT_TIMEOUT = Duration.ofMinutes(15)

        fun of(
            memberId: Long,
            idempotencyKey: IdempotencyKey,
            order: NewOrder,
            skus: List<OrderableSku>,
            now: Instant,
        ): Order {
            val skusById = skus.filter { it.onSale }.associateBy { it.skuId }
            val items = order.items.map {
                Item(skusById[it.skuId] ?: throw BaseException(ErrorCode.SKU_UNAVAILABLE), it.quantity)
            }
            if (order.items.zip(items).any { (requested, item) -> requested.expectedUnitPrice != item.sku.unitPrice }) {
                throw BaseException(ErrorCode.PRICE_CHANGED)
            }
            val createdAt = now.truncatedTo(ChronoUnit.MICROS)
            return Order(
                memberId,
                idempotencyKey,
                items,
                order.shippingAddress,
                totalAmount(items),
                createdAt,
                createdAt + PAYMENT_TIMEOUT,
            )
        }

        private fun totalAmount(items: List<Item>): Long = try {
            items.fold(0L) { total, item ->
                Math.addExact(total, Math.multiplyExact(item.sku.unitPrice, item.quantity.toLong()))
            }
        } catch (_: ArithmeticException) {
            throw BaseException(ErrorCode.INVALID_INPUT, "주문 금액이 허용 범위를 넘었습니다")
        }
    }
}
