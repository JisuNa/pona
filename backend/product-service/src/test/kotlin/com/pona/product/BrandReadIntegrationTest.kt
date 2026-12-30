package com.pona.product

import org.hamcrest.Matchers.contains
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureMockMvc
@Testcontainers
class BrandReadIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
) {
    @BeforeEach
    fun setUp() {
        jdbcTemplate.update("DELETE FROM brands")
    }

    @Test
    fun `인증 없이 브랜드를 이름 오름차순으로 조회한다`() {
        jdbcTemplate.update("INSERT INTO brands (id, name, description) VALUES (1, '다온', '설명'), (2, '가온', '설명'), (3, '나온', '설명')")
        mockMvc.get("/brands").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data.items[*].id") { value(contains(2, 3, 1)) }
            jsonPath("$.data.items[*].name") { value(contains("가온", "나온", "다온")) }
        }
    }

    @Test
    fun `브랜드가 없으면 빈 목록을 반환한다`() {
        mockMvc.get("/brands").andExpect {
            status { isOk() }
            jsonPath("$.data.items") { isArray() }
            jsonPath("$.data.items") { isEmpty() }
        }
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
