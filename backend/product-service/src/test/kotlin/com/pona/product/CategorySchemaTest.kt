package com.pona.product

import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@Testcontainers
class CategorySchemaTest {
    private val dataSource = DriverManagerDataSource(mysql.jdbcUrl, mysql.username, mysql.password)
    private val jdbcTemplate = JdbcTemplate(dataSource)

    @BeforeEach
    fun setUp() {
        Flyway.configure().dataSource(dataSource).load().migrate()
        jdbcTemplate.update("DELETE FROM products")
        jdbcTemplate.update("DELETE FROM categories ORDER BY id DESC")
        jdbcTemplate.update("DELETE FROM brands")
        jdbcTemplate.update("INSERT INTO brands (id, name, description) VALUES (1, '브랜드', '설명')")
        insertCategory(1, null, "남성")
        insertCategory(2, null, "여성")
        insertCategory(11, 1, "상의")
    }

    @Test
    fun `다른 상위 카테고리 아래에는 같은 이름을 등록할 수 있다`() {
        assertEquals(1, insertCategory(21, 2, "상의"))
    }

    @Test
    fun `같은 상위 카테고리 아래에 같은 이름을 두 번 등록할 수 없다`() {
        assertRejectedBy("uk_categories_parent_id_name") { insertCategory(12, 1, "상의") }
    }

    @Test
    fun `최상위 카테고리에 같은 이름을 두 번 등록할 수 없다`() {
        assertRejectedBy("uk_categories_root_name") { insertCategory(3, null, "남성") }
    }

    @Test
    fun `없는 상위 카테고리 아래에 등록할 수 없다`() {
        assertRejectedBy("fk_categories_parent") { insertCategory(12, 999, "하의") }
    }

    @Test
    fun `없는 카테고리로 상품을 등록할 수 없다`() {
        assertRejectedBy("fk_products_category") {
            jdbcTemplate.update("INSERT INTO products (category_id, brand_id, name, description, status) VALUES (999, 1, '셔츠', '설명', 'ON_SALE')")
        }
    }

    @Test
    fun `하위 카테고리가 있는 카테고리는 삭제할 수 없다`() {
        assertRejectedBy("fk_categories_parent") { jdbcTemplate.update("DELETE FROM categories WHERE id = 1") }
    }

    private fun insertCategory(id: Long, parentId: Long?, name: String) = jdbcTemplate.update(
        "INSERT INTO categories (id, parent_id, name, sort_order) VALUES (?, ?, ?, 0)",
        id, parentId, name,
    )

    private fun assertRejectedBy(constraint: String, statement: () -> Unit) {
        val message = assertThrows<DataIntegrityViolationException> { statement() }.message.orEmpty()
        assertTrue(message.contains(constraint), message)
    }

    companion object {
        @Container
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
