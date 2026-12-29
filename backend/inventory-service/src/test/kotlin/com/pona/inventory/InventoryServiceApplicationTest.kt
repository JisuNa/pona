package com.pona.inventory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.jdbc.core.JdbcTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest
@Testcontainers
class InventoryServiceApplicationTest(
    @Autowired private val jdbc: JdbcTemplate,
) {
    @Test
    fun `컨텍스트가 기동되고 재고 테이블 마이그레이션이 적용된다`() {
        val scripts = jdbc.queryForList(
            "SELECT script FROM flyway_schema_history WHERE success = 1",
            String::class.java,
        )
        val tables = jdbc.queryForList(
            "SELECT table_name FROM information_schema.tables WHERE table_schema = 'inventory'",
            String::class.java,
        )
        assertEquals(listOf("V1__create_inventory.sql"), scripts)
        assertEquals(
            setOf("flyway_schema_history", "inventory", "inventory_order", "inventory_change", "sold_out_outbox"),
            tables.toSet(),
        )
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("inventory")
    }
}
