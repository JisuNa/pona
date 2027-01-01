package com.pona.payment

import com.pona.payment.domain.model.Order
import com.pona.payment.domain.model.OrderStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class OrderTest {
    @Test
    fun `상품이 한 종이면 상품 이름이 주문명이다`() {
        assertEquals("쿠션", nameOf("쿠션"))
        assertEquals("가".repeat(100), nameOf("가".repeat(100)))
    }

    @Test
    fun `상품이 여러 종이면 SKU ID가 가장 작은 상품 이름에 나머지 종수를 붙인다`() {
        val items = listOf(Order.Item(42, "퍼프"), Order.Item(7, "쿠션"), Order.Item(50, "립밤"))

        assertEquals("쿠션 외 2건", Order(10, OrderStatus.PENDING_PAYMENT, 1000, items).displayName())
    }

    @Test
    fun `100자를 넘으면 상품 이름만 줄인다`() {
        assertEquals("가".repeat(100), nameOf("가".repeat(255)))
        assertEquals("가".repeat(95) + " 외 1건", nameOf("가".repeat(255), "퍼프"))
    }

    @Test
    fun `이모지를 반으로 자르지 않는다`() {
        assertEquals("가".repeat(99), nameOf("가".repeat(99) + "😀"))
        assertEquals("가".repeat(98) + "😀", nameOf("가".repeat(98) + "😀😀"))
    }

    private fun nameOf(vararg productNames: String): String = Order(
        10,
        OrderStatus.PENDING_PAYMENT,
        1000,
        productNames.mapIndexed { index, name -> Order.Item(index + 1L, name) },
    ).displayName()
}
