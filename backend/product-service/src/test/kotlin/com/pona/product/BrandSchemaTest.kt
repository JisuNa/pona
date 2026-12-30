package com.pona.product

import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.dao.DataAccessException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.DriverManagerDataSource
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@Testcontainers
class BrandSchemaTest {
    private val dataSource = DriverManagerDataSource(mysql.jdbcUrl, mysql.username, mysql.password)
    private val jdbcTemplate = JdbcTemplate(dataSource)

    @BeforeEach
    fun setUp() {
        Flyway.configure().dataSource(dataSource).load().migrate()
        jdbcTemplate.update("DELETE FROM products")
        jdbcTemplate.update("DELETE FROM categories ORDER BY id DESC")
        jdbcTemplate.update("DELETE FROM brands")
        jdbcTemplate.update("INSERT INTO categories (id, name, sort_order) VALUES (10, '메이크업', 0)")
        insertBrand(1, "브랜드")
    }

    @Test
    fun `배너 없이 브랜드를 등록할 수 있다`() {
        assertEquals(1, jdbcTemplate.update("INSERT INTO brands (name, description, banner_image_url) VALUES ('배너 없음', '', NULL)"))
    }

    @Test
    fun `같은 이름의 브랜드를 두 번 등록할 수 없다`() {
        assertRejectedBy("uk_brands_name") { insertBrand(2, "브랜드") }
    }

    @Test
    fun `브랜드 없이 상품을 등록할 수 없다`() {
        assertRejectedBy("brand_id") {
            jdbcTemplate.update("INSERT INTO products (category_id, name, description, status) VALUES (10, '틴트', '설명', 'ON_SALE')")
        }
    }

    @Test
    fun `없는 브랜드로 상품을 등록할 수 없다`() {
        assertRejectedBy("fk_products_brand") { insertProduct(999) }
    }

    @Test
    fun `상품이 있는 브랜드는 삭제할 수 없다`() {
        insertProduct(1)
        assertRejectedBy("fk_products_brand") { jdbcTemplate.update("DELETE FROM brands WHERE id = 1") }
    }

    private fun insertBrand(id: Long, name: String) =
        jdbcTemplate.update("INSERT INTO brands (id, name, description) VALUES (?, ?, '설명')", id, name)

    private fun insertProduct(brandId: Long) = jdbcTemplate.update(
        "INSERT INTO products (category_id, brand_id, name, description, status) VALUES (10, ?, '틴트', '설명', 'ON_SALE')",
        brandId,
    )

    private fun assertRejectedBy(constraint: String, statement: () -> Unit) {
        val message = assertThrows<DataAccessException> { statement() }.message.orEmpty()
        assertTrue(message.contains(constraint), message)
    }

    companion object {
        @Container
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
