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
class CategoryReadIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
) {
    @BeforeEach
    fun setUp() {
        jdbcTemplate.update("DELETE FROM categories ORDER BY id DESC")
    }

    @Test
    fun `카테고리를 3단계 트리로 표시 순서와 식별자 순서대로 조회한다`() {
        jdbcTemplate.update(
            """
            INSERT INTO categories (id, parent_id, name, sort_order)
            VALUES (1, NULL, '여성', 1), (2, NULL, '남성', 0), (3, NULL, '아동', 1),
                   (11, 1, '하의', 1), (12, 1, '상의', 0), (13, 1, '신발', 1),
                   (121, 12, '셔츠', 0)
            """,
        )
        mockMvc.get("/categories").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("200.1") }
            jsonPath("$.data.items[*].id") { value(contains(2, 1, 3)) }
            jsonPath("$.data.items[0].children") { isEmpty() }
            jsonPath("$.data.items[1].name") { value("여성") }
            jsonPath("$.data.items[1].sortOrder") { value(1) }
            jsonPath("$.data.items[1].children[*].id") { value(contains(12, 11, 13)) }
            jsonPath("$.data.items[1].children[0].children[*].id") { value(contains(121)) }
            jsonPath("$.data.items[1].children[0].children[0].name") { value("셔츠") }
            jsonPath("$.data.items[1].children[0].children[0].children") { isEmpty() }
        }
    }

    @Test
    fun `카테고리가 없으면 빈 목록을 반환한다`() {
        mockMvc.get("/categories").andExpect {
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
