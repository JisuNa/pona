package com.pona.inventory

import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureMockMvc
abstract class IntegrationTest {
    @Autowired
    protected lateinit var mockMvc: MockMvc

    @Autowired
    protected lateinit var jdbcTemplate: JdbcTemplate

    @BeforeEach
    fun clearTables() {
        listOf("sold_out_outbox", "inventory_change", "inventory_order", "inventory")
            .forEach { jdbcTemplate.update("DELETE FROM $it") }
    }

    protected fun add(vararg items: Pair<Long, Int>): ResultActionsDsl = post("/internal/inventories", body(*items))

    protected fun decrease(orderId: Long, vararg items: Pair<Long, Int>): ResultActionsDsl =
        post("/internal/orders/$orderId/decrease", body(*items))

    protected fun restore(orderId: Long): ResultActionsDsl = mockMvc.post("/internal/orders/$orderId/restore")

    protected fun ResultActionsDsl.andExpectStatus(expected: String) = andExpect {
        status { isOk() }
        jsonPath("$.data.status") { value(expected) }
    }

    protected fun ResultActionsDsl.andExpectError(status: Int, code: String) = andExpect {
        status { isEqualTo(status) }
        jsonPath("$.code") { value(code) }
        jsonPath("$.message") { isNotEmpty() }
        jsonPath("$.status") { value(status) }
    }

    protected fun quantities(): Map<Long, Long> = jdbcTemplate.query("SELECT sku_id, quantity FROM inventory") { rs, _ ->
        rs.getLong("sku_id") to rs.getLong("quantity")
    }.toMap()

    protected fun orders(): Map<Long, String> = jdbcTemplate.query("SELECT order_id, status FROM inventory_order") { rs, _ ->
        rs.getLong("order_id") to rs.getString("status")
    }.toMap()

    protected fun changes(): List<String> = jdbcTemplate.queryForList(
        "SELECT CONCAT_WS(' ', sku_id, IFNULL(order_id, '-'), reason, quantity_change) FROM inventory_change ORDER BY id",
        String::class.java,
    ).filterNotNull()

    protected fun soldOuts(): List<Pair<Long, Boolean>> =
        jdbcTemplate.query("SELECT sku_id, sold_out FROM sold_out_outbox ORDER BY id") { rs, _ ->
            rs.getLong("sku_id") to rs.getBoolean("sold_out")
        }

    protected fun snapshot(): List<Any> = listOf(quantities(), orders(), changes(), soldOuts())

    private fun post(url: String, body: String): ResultActionsDsl = mockMvc.post(url) {
        contentType = MediaType.APPLICATION_JSON
        content = body
    }

    private fun body(vararg items: Pair<Long, Int>): String =
        items.joinToString(prefix = """{"items": [""", postfix = "]}") { (skuId, quantity) ->
            """{"skuId": $skuId, "quantity": $quantity}"""
        }

    companion object {
        @ServiceConnection
        @JvmStatic
        val mysql: MySQLContainer = MySQLContainer("mysql:8.4.13")
            .withDatabaseName("inventory")
            .withUsername("root")
            .withCommand("--innodb-lock-wait-timeout=1")
            .apply { start() }
    }
}
