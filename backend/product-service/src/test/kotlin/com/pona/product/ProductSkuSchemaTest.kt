package com.pona.product

import org.flywaydb.core.Flyway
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
class ProductSkuSchemaTest {
    private val dataSource = DriverManagerDataSource(mysql.jdbcUrl, mysql.username, mysql.password)
    private val jdbcTemplate = JdbcTemplate(dataSource)

    @BeforeEach
    fun setUp() {
        Flyway.configure().dataSource(dataSource).load().migrate()
        listOf(
            "product_sku_option_values", "product_skus", "product_option_values", "product_option_groups", "products", "categories", "brands",
        ).forEach { jdbcTemplate.update("DELETE FROM $it") }
        jdbcTemplate.update("INSERT INTO categories (id, name, sort_order) VALUES (10, '메이크업', 0)")
        jdbcTemplate.update("INSERT INTO brands (id, name, description) VALUES (1, '브랜드', '설명')")
        jdbcTemplate.update("INSERT INTO products (id, category_id, brand_id, name, description, status) VALUES (1, 10, 1, '틴트', '설명', 'ON_SALE')")
        jdbcTemplate.update("INSERT INTO product_option_groups (id, product_id, name) VALUES (1, 1, '색상'), (2, 1, '사이즈')")
        jdbcTemplate.update(
            """
            INSERT INTO product_option_values (id, option_group_id, name, color_code, sort_order)
            VALUES (11, 1, '01호', '#D9476A', 0), (12, 1, '02호', '#F2705E', 1), (21, 2, '본품', NULL, 0)
            """,
        )
        insertSku(101, "TINT-01", "11-21")
        jdbcTemplate.update("INSERT INTO product_sku_option_values (sku_id, option_group_id, option_value_id) VALUES (101, 1, 11), (101, 2, 21)")
    }

    @Test
    fun `같은 상품에 같은 옵션 조합이나 기본 SKU를 두 번 등록할 수 없다`() {
        assertRejectedBy("uk_product_skus_product_id_option_key") { insertSku(102, "TINT-02", "11-21") }
        insertSku(103, "TINT-03", "")
        assertRejectedBy("uk_product_skus_product_id_option_key") { insertSku(104, "TINT-04", "") }
    }

    @Test
    fun `SKU 코드는 대소문자가 달라도 중복될 수 없다`() {
        assertRejectedBy("uk_product_skus_sku_code") { insertSku(102, "tint-01", "12-21") }
    }

    @Test
    fun `SKU는 한 옵션 종류에서 값을 하나만 고를 수 있다`() {
        assertRejectedBy("product_sku_option_values.PRIMARY") { selectOption(101, 1, 12) }
    }

    @Test
    fun `SKU는 옵션 종류에 속하지 않은 옵션값을 고를 수 없다`() {
        insertSku(102, "TINT-02", "12-21")
        assertRejectedBy("fk_product_sku_option_values_option_value") { selectOption(102, 2, 12) }
    }

    @Test
    fun `SKU가 고른 옵션값은 삭제할 수 없다`() {
        assertRejectedBy("fk_product_sku_option_values_option_value") {
            jdbcTemplate.update("DELETE FROM product_option_values WHERE id = 11")
        }
    }

    @Test
    fun `같은 옵션 종류에 같은 이름의 옵션값을 두 번 등록할 수 없다`() {
        assertRejectedBy("uk_product_option_values_option_group_id_name") {
            jdbcTemplate.update("INSERT INTO product_option_values (option_group_id, name, sort_order) VALUES (1, '01호', 2)")
        }
    }

    private fun insertSku(id: Long, skuCode: String, optionKey: String) = jdbcTemplate.update(
        "INSERT INTO product_skus (id, product_id, sku_code, price, status, stock, option_key) VALUES (?, 1, ?, 15000, 'ON_SALE', 10, ?)",
        id, skuCode, optionKey,
    )

    private fun selectOption(skuId: Long, optionGroupId: Long, optionValueId: Long) = jdbcTemplate.update(
        "INSERT INTO product_sku_option_values (sku_id, option_group_id, option_value_id) VALUES (?, ?, ?)",
        skuId, optionGroupId, optionValueId,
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
