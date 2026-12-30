package com.pona.product

import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import org.hamcrest.Matchers.contains
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.request
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureMockMvc
@Testcontainers
class ProductSkuAdminIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
) {
    @BeforeEach
    fun setUp() {
        listOf(
            "product_sku_option_values", "product_skus", "product_option_values", "product_option_groups", "products",
        ).forEach { jdbcTemplate.update("DELETE FROM $it") }
        jdbcTemplate.update("DELETE FROM categories ORDER BY id DESC")
        jdbcTemplate.update("DELETE FROM brands")
        jdbcTemplate.update("INSERT INTO brands (id, name, description) VALUES (1, '브랜드', '설명')")
        jdbcTemplate.update(
            """
            INSERT INTO categories (id, parent_id, name, sort_order)
            VALUES (1, NULL, '메이크업', 0), (10, 1, '베이스', 0), (100, 10, '쿠션', 0), (20, NULL, '향수', 1)
            """,
        )
        jdbcTemplate.update(
            """
            INSERT INTO products (id, category_id, brand_id, name, description, status)
            VALUES (1, 100, 1, '커버 쿠션', '설명', 'HIDDEN'), (2, 20, 1, '100% 향수', '설명', 'ON_SALE')
            """,
        )
        jdbcTemplate.update("INSERT INTO product_option_groups (id, product_id, name) VALUES (1, 1, '색상'), (2, 1, '용량')")
        jdbcTemplate.update(
            """
            INSERT INTO product_option_values (id, option_group_id, name, sort_order)
            VALUES (1, 2, '50ml', 0), (2, 1, '01호', 0), (3, 1, '02호', 1)
            """,
        )
        jdbcTemplate.update(
            """
            INSERT INTO product_skus (id, product_id, sku_code, price, status, stock, option_key)
            VALUES (11, 1, 'CUSHION-01', 18000, 'ON_SALE', 10, '1-2'), (12, 1, 'CUSHION-02', 18000, 'STOPPED', 0, '1-3'),
                   (21, 2, 'PERFUME', 50000, 'ON_SALE', 5, '')
            """,
        )
        jdbcTemplate.update(
            """
            INSERT INTO product_sku_option_values (sku_id, option_group_id, option_value_id)
            VALUES (11, 1, 2), (11, 2, 1), (12, 1, 3), (12, 2, 1)
            """,
        )
    }

    @Test
    fun `SKU별 재고를 상품과 검색어로 조회한다`() {
        list().andExpect {
            status { isOk() }
            jsonPath("$.data.items[*].skuId") { value(contains(21, 12, 11)) }
            jsonPath("$.data.items[*].skuCode") { value(contains("PERFUME", "CUSHION-02", "CUSHION-01")) }
            jsonPath("$.data.items[*].productId") { value(contains(2, 1, 1)) }
            jsonPath("$.data.items[*].productName") { value(contains("100% 향수", "커버 쿠션", "커버 쿠션")) }
            jsonPath("$.data.items[*].optionText") { value(contains(null, "02호 / 50ml", "01호 / 50ml")) }
            jsonPath("$.data.items[*].status") { value(contains("ON_SALE", "STOPPED", "ON_SALE")) }
            jsonPath("$.data.items[*].stock") { value(contains(5, 0, 10)) }
            jsonPath("$.data.totalElements") { value(3) }
            jsonPath("$.data.totalPages") { value(1) }
        }
        listOf(
            arrayOf("productId" to "1") to listOf(12, 11),
            arrayOf("productId" to "999") to emptyList(),
            arrayOf("keyword" to " 쿠션 ") to listOf(12, 11),
            arrayOf("keyword" to "cushion-02") to listOf(12),
            arrayOf("keyword" to "%") to listOf(21),
            arrayOf("keyword" to " ") to listOf(21, 12, 11),
            arrayOf("productId" to "2", "keyword" to "쿠션") to emptyList(),
            arrayOf("page" to "1", "size" to "2") to listOf(11),
        ).forEach { (params, ids) ->
            list(*params).andExpect {
                status { isOk() }
                jsonPath("$.data.items[*].skuId") { if (ids.isEmpty()) isEmpty() else value(contains(*ids.toTypedArray())) }
                jsonPath("$.data.totalElements") { value(if (params[0].first == "page") 3 else ids.size) }
            }
        }
        listOf("productId" to "abc", "page" to "-1", "size" to "0").forEach { list(it).expectInvalid() }
    }

    @Test
    fun `SKU 코드와 가격만 바꾼다`() {
        update(11, "cushion-new", 100).andExpect {
            status { isOk() }
            jsonPath("$.data.id") { value(11) }
        }
        assertEquals(listOf("CUSHION-NEW", "100", "ON_SALE", "10"), sku(11))
        update(11, "Cushion-New", 100).andExpect { status { isOk() } }
        update(11, " ${"a".repeat(50)} ", 100).andExpect { status { isOk() } }
        assertEquals("A".repeat(50), sku(11).first())
        update(11, " perfume ", 100).expectError(409, "DUPLICATE_SKU_CODE")
        update(999, "NEW", 100).expectError(404, "SKU_NOT_FOUND")
        listOf("{}", """{"skuCode": "A"}""", """{"skuCode": " ", "price": 1}""", """{"skuCode": "A", "price": 0}""").forEach {
            send(HttpMethod.PATCH, "/admin/skus/11", it).expectInvalid()
        }
        update(11, "A".repeat(51), 1).expectInvalid()
        send(HttpMethod.PATCH, "/admin/skus/abc", """{"skuCode": "A", "price": 1}""").expectInvalid()
    }

    @Test
    fun `SKU 판매를 중지하고 재개한다`() {
        listOf("STOPPED", "ON_SALE").forEach {
            send(HttpMethod.PUT, "/admin/skus/11/status", """{"status": "$it"}""").andExpect {
                status { isOk() }
                jsonPath("$.data.id") { value(11) }
            }
            assertEquals(listOf("CUSHION-01", "18000", it, "10"), sku(11))
        }
        send(HttpMethod.PUT, "/admin/skus/999/status", """{"status": "STOPPED"}""").expectError(404, "SKU_NOT_FOUND")
        listOf("{}", """{"status": "HIDDEN"}""").forEach { send(HttpMethod.PUT, "/admin/skus/11/status", it).expectInvalid() }
    }

    @Test
    fun `재고를 증감량으로 조정하고 변경 후 재고를 반환한다`() {
        listOf(10 to 20, -3 to 17, -17 to 0, Int.MAX_VALUE to Int.MAX_VALUE, -Int.MAX_VALUE to 0).forEach { (delta, stock) ->
            adjust(11, delta).andExpect {
                status { isOk() }
                jsonPath("$.data.skuId") { value(11) }
                jsonPath("$.data.stock") { value(stock) }
            }
        }
    }

    @Test
    fun `재고 범위를 벗어나는 조정은 409이고 재고를 바꾸지 않는다`() {
        listOf(-11, Int.MIN_VALUE).forEach { adjust(11, it).expectError(409, "INSUFFICIENT_STOCK") }
        listOf(Int.MAX_VALUE, Int.MAX_VALUE - 9).forEach { adjust(11, it).expectError(409, "STOCK_LIMIT_EXCEEDED") }
        listOf(1, -1).forEach { adjust(999, it).expectError(404, "SKU_NOT_FOUND") }
        listOf("{}", """{"delta": 0}""", """{"delta": 1.5}""", """{"delta": null}""", """{"delta": 2147483648}""").forEach {
            send(HttpMethod.POST, "/admin/skus/11/stock-adjustments", it).expectInvalid()
        }
        assertEquals("10", sku(11).last())
    }

    @Test
    fun `동시에 차감해도 재고가 0 아래로 내려가지 않는다`() {
        val statuses = Executors.newFixedThreadPool(8).use { pool ->
            (1..20).map { CompletableFuture.supplyAsync({ adjust(11, -1).andReturn().response.status }, pool) }.map { it.get() }
        }
        assertEquals(mapOf(200 to 10, 409 to 10), statuses.groupingBy { it }.eachCount())
        assertEquals("0", sku(11).last())
    }

    private fun send(method: HttpMethod, path: String, body: String? = null): ResultActionsDsl = mockMvc.request(method, path) {
        if (body != null) {
            contentType = MediaType.APPLICATION_JSON
            content = body
        }
    }

    private fun ResultActionsDsl.expectError(status: Int, code: String, message: String? = null) {
        andExpect {
            status { isEqualTo(status) }
            jsonPath("$.code") { value(code) }
            jsonPath("$.status") { value(status) }
            jsonPath("$.message") { if (message == null) isNotEmpty() else value(message) }
        }
    }

    private fun ResultActionsDsl.expectInvalid() = expectError(400, "INVALID_INPUT")

    private fun list(vararg params: Pair<String, String>) = mockMvc.get("/admin/skus") {
        params.forEach { (name, value) -> param(name, value) }
    }

    private fun update(id: Long, skuCode: String, price: Long) =
        send(HttpMethod.PATCH, "/admin/skus/$id", """{"skuCode": "$skuCode", "price": $price}""")

    private fun adjust(id: Long, delta: Int) =
        send(HttpMethod.POST, "/admin/skus/$id/stock-adjustments", """{"delta": $delta}""")

    private fun sku(id: Long): List<String> =
        jdbcTemplate.queryForMap("SELECT sku_code, price, status, stock FROM product_skus WHERE id = ?", id).values.map { it.toString() }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")
    }
}
