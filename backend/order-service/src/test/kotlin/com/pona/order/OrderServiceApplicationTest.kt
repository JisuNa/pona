package com.pona.order

import com.pona.order.application.OrderStockService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.scheduling.config.FixedDelayTask
import org.springframework.scheduling.config.ScheduledTaskHolder
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer
import java.time.Duration

@SpringBootTest
@Testcontainers
@MockitoBean(types = [OrderStockService::class])
class OrderServiceApplicationTest(
    @Autowired private val jdbcTemplate: JdbcTemplate,
    @Autowired private val scheduledTaskHolder: ScheduledTaskHolder,
) {
    @Test
    fun `컨텍스트가 기동되고 주문 테이블 마이그레이션이 적용된다`() {
        val scripts = jdbcTemplate.queryForList(
            "SELECT script FROM flyway_schema_history WHERE success = 1",
            String::class.java,
        )
        val tables = jdbcTemplate.queryForList(
            "SELECT table_name FROM information_schema.tables WHERE table_schema = 'order'",
            String::class.java,
        )
        assertEquals(listOf("V1__create_order.sql"), scripts)
        assertEquals(setOf("flyway_schema_history", "order", "order_item", "order_shipping_address"), tables.toSet())
    }

    @Test
    fun `재고 스케줄러는 끝난 뒤 5초를 쉬고 다시 실행한다`() {
        val task = scheduledTaskHolder.scheduledTasks.single().task as FixedDelayTask

        assertEquals(Duration.ofSeconds(5), task.intervalDuration)
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("order")
    }
}
