package com.pona.inventory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class InventoryServiceApplicationTest : IntegrationTest() {
    @Test
    fun `컨텍스트가 기동되고 재고 테이블 마이그레이션이 적용된다`() {
        val scripts = jdbcTemplate.queryForList(
            "SELECT script FROM flyway_schema_history WHERE success = 1",
            String::class.java,
        )
        val tables = jdbcTemplate.queryForList(
            "SELECT table_name FROM information_schema.tables WHERE table_schema = 'inventory'",
            String::class.java,
        )
        assertEquals(listOf("V1__create_inventory.sql"), scripts)
        assertEquals(
            setOf("flyway_schema_history", "inventory", "inventory_order", "inventory_change", "sold_out_outbox"),
            tables.toSet(),
        )
    }
}
