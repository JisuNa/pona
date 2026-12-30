package com.pona.inventory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class InventoryIntegrationTest : IntegrationTest() {
    @Test
    fun `처음 등록하면 수량이 0이어도 재고와 이력, 첫 품절 알림을 저장한다`() {
        add(25L to 10, 11L to 0).andExpect { status { isOk() } }

        assertEquals(mapOf(11L to 0L, 25L to 10L), quantities())
        assertEquals(listOf("11 - INITIAL 0", "25 - INITIAL 10"), changes())
        assertEquals(listOf(11L to true, 25L to false), soldOuts())
    }

    @Test
    fun `최초 수량이 같으면 재고가 바뀐 뒤에도 기존 값을 두고 새 SKU만 등록한다`() {
        add(11L to 2)
        decrease(1001, 11L to 2)

        add(11L to 2, 25L to 10).andExpect { status { isOk() } }

        assertEquals(mapOf(11L to 0L, 25L to 10L), quantities())
        assertEquals(listOf("11 - INITIAL 2", "11 1001 ORDER -2", "25 - INITIAL 10"), changes())
        assertEquals(listOf(11L to false, 11L to true, 25L to false), soldOuts())
    }

    @Test
    fun `최초 수량이 다르면 현재 재고와 같아도 새 SKU까지 모두 거절한다`() {
        add(11L to 2)
        decrease(1001, 11L to 1)
        val before = snapshot()

        add(5L to 3, 11L to 1).andExpectError(409, "INITIAL_QUANTITY_CONFLICT")

        assertEquals(before, snapshot())
    }

    @Test
    fun `모두 차감할 수 있으면 차감하고 0이 된 SKU만 품절로 알린다`() {
        add(11L to 2, 25L to 10)

        decrease(1001, 25L to 1, 11L to 2).andExpectStatus("DECREASED")

        assertEquals(mapOf(11L to 0L, 25L to 9L), quantities())
        assertEquals(mapOf(1001L to "DECREASED"), orders())
        assertEquals(listOf("11 1001 ORDER -2", "25 1001 ORDER -1"), changes().drop(2))
        assertEquals(listOf(11L to true), soldOuts().drop(2))
    }

    @Test
    fun `하나라도 부족하면 먼저 차감한 SKU를 되돌리고 거절로 확정한다`() {
        add(11L to 2, 25L to 1)

        decrease(1001, 11L to 2, 25L to 2).andExpectStatus("REJECTED")

        assertEquals(mapOf(11L to 2L, 25L to 1L), quantities())
        assertEquals(mapOf(1001L to "REJECTED"), orders())
        assertEquals(2, changes().size)
        assertEquals(2, soldOuts().size)
    }

    @Test
    fun `등록되지 않은 SKU가 있으면 기록 없이 503을 반환하고 등록 후 다시 차감할 수 있다`() {
        add(11L to 2)
        val before = snapshot()

        decrease(1001, 11L to 2, 25L to 1).andExpectError(503, "INVENTORY_NOT_READY")
        assertEquals(before, snapshot())

        add(25L to 1)
        decrease(1001, 11L to 2, 25L to 1).andExpectStatus("DECREASED")
    }

    @Test
    fun `부족한 SKU와 등록되지 않은 SKU가 함께 있으면 SKU 번호가 작은 쪽을 따른다`() {
        add(11L to 1)

        decrease(1001, 25L to 1, 11L to 2).andExpectStatus("REJECTED")
        decrease(1002, 11L to 2, 5L to 1).andExpectError(503, "INVENTORY_NOT_READY")

        assertEquals(mapOf(1001L to "REJECTED"), orders())
        assertEquals(mapOf(11L to 1L), quantities())
    }

    @ParameterizedTest
    @ValueSource(strings = ["DECREASED", "REJECTED", "RESTORED", "CANCELLED"])
    fun `기록이 있는 주문을 다시 차감하면 저장된 상태를 반환하고 아무것도 바꾸지 않는다`(status: String) {
        add(11L to 2)
        jdbcTemplate.update("INSERT INTO inventory_order VALUES (1001, ?)", status)
        val before = snapshot()

        decrease(1001, 11L to 1).andExpectStatus(status)

        assertEquals(before, snapshot())
    }

    @Test
    fun `차감한 주문을 복구하면 수량을 한 번만 되돌리고 품절이 풀린 SKU만 알린다`() {
        add(11L to 2, 25L to 10)
        decrease(1001, 11L to 2, 25L to 1)

        restore(1001).andExpectStatus("RESTORED")
        restore(1001).andExpectStatus("RESTORED")

        assertEquals(mapOf(11L to 2L, 25L to 10L), quantities())
        assertEquals(mapOf(1001L to "RESTORED"), orders())
        assertEquals(listOf("11 1001 RESTORE 2", "25 1001 RESTORE 1"), changes().drop(4))
        assertEquals(listOf(11L to true, 11L to false), soldOuts().drop(2))
    }

    @Test
    fun `기록이 없는 주문을 복구하면 취소로 남겨 늦게 온 차감을 막는다`() {
        add(11L to 2)

        restore(1001).andExpectStatus("CANCELLED")
        decrease(1001, 11L to 1).andExpectStatus("CANCELLED")

        assertEquals(mapOf(1001L to "CANCELLED"), orders())
        assertEquals(mapOf(11L to 2L), quantities())
        assertEquals(1, changes().size)
    }

    @ParameterizedTest
    @ValueSource(strings = ["REJECTED", "RESTORED", "CANCELLED"])
    fun `차감 상태가 아닌 주문을 복구하면 저장된 상태를 반환하고 아무것도 바꾸지 않는다`(status: String) {
        add(11L to 2)
        jdbcTemplate.update("INSERT INTO inventory_order VALUES (1001, ?)", status)
        val before = snapshot()

        restore(1001).andExpectStatus(status)

        assertEquals(before, snapshot())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "DELETE FROM inventory_change WHERE order_id = 1001",
            "UPDATE inventory SET quantity = 4294967295 WHERE sku_id = 25",
        ],
    )
    fun `차감 이력이 없거나 재고를 늘리지 못하면 복구 전체를 롤백한다`(corruption: String) {
        add(11L to 2, 25L to 10)
        decrease(1001, 11L to 2, 25L to 1)
        jdbcTemplate.update(corruption)
        val before = snapshot()

        assertThrows(Exception::class.java) { restore(1001) }

        assertEquals(before, snapshot())
    }
}
