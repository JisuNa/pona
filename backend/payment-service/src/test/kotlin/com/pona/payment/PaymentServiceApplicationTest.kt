package com.pona.payment

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.jdbc.core.JdbcTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["TOSS_SECRET_KEY=test_sk"])
@Testcontainers
class PaymentServiceApplicationTest(
    @Autowired private val jdbcTemplate: JdbcTemplate,
) {
    @Test
    fun `컨텍스트가 기동되고 결제 테이블 마이그레이션이 적용된다`() {
        val scripts = jdbcTemplate.queryForList(
            "SELECT script FROM flyway_schema_history WHERE success = 1",
            String::class.java,
        )
        val tables = jdbcTemplate.queryForList(
            "SELECT table_name FROM information_schema.tables WHERE table_schema = 'payment'",
            String::class.java,
        )
        assertEquals(listOf("V1__create_payment.sql"), scripts)
        assertEquals(
            setOf("flyway_schema_history", "payment", "ledger_transaction", "ledger_detail"),
            tables.toSet(),
        )
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("payment")
    }
}
