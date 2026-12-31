package com.pona.product

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ProductInventoryIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
) {
    @BeforeEach
    fun setUp() {
        (TABLES + listOf("category", "brand")).forEach { jdbcTemplate.update("DELETE FROM $it") }
        jdbcTemplate.update("INSERT INTO brand (id, name, description) VALUES (1, '브랜드', '설명')")
        jdbcTemplate.update("INSERT INTO category (id, parent_id, name, sort_order) VALUES (1, NULL, '메이크업', 0)")
        jdbcTemplate.update(
            """
            INSERT INTO product (id, category_id, brand_id, name, description, status)
            VALUES (1, 1, 1, '파운데이션', '설명', 'ON_SALE')
            """,
        )
        jdbcTemplate.update("INSERT INTO product_option_group (id, product_id, name) VALUES (1, 1, '색상')")
        jdbcTemplate.update("INSERT INTO product_option_value (id, option_group_id, name, sort_order) VALUES (1, 1, '01호', 0), (2, 1, '02호', 1)")
        jdbcTemplate.update(
            """
            INSERT INTO product_sku (id, product_id, sku_code, price, status, stock, option_key)
            VALUES (1, 1, 'FOUNDATION-01', 18000, 'ON_SALE', 10, '1')
            """,
        )
        jdbcTemplate.update("INSERT INTO product_sku_option_value (sku_id, option_group_id, option_value_id) VALUES (1, 1, 1)")
        calls.clear()
        respond = { reply(it, 200) }
    }

    @Test
    fun `상품을 등록하면 모든 SKU의 초기 재고를 한 번에 등록한다`() {
        addProduct().andExpect { status { isOk() } }

        assertCalled("""{"items":[{"skuId":${skuId("CUSHION-01")},"quantity":50},{"skuId":${skuId("CUSHION-02")},"quantity":0}]}""")
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 50, 1_000_000_000])
    fun `SKU를 추가하면 그 SKU의 초기 재고만 등록한다`(stock: Int) {
        addSku(stock = stock).andExpect { status { isOk() } }

        assertCalled("""{"items":[{"skuId":${skuId("FOUNDATION-02")},"quantity":$stock}]}""")
    }

    @ParameterizedTest
    @ValueSource(ints = [400, 409, 500, 503])
    fun `재고 서비스가 에러로 응답하면 503을 반환하고 저장하지 않는다`(status: Int) = assertRolledBack { reply(it, status) }

    @Test
    fun `재고 응답이 끊기면 503을 반환하고 저장하지 않는다`() = assertRolledBack { it.close() }

    @Test
    fun `재고 응답이 3초를 넘으면 503을 반환하고 저장하지 않는다`() = assertRolledBack {
        Thread.sleep(4500)
        reply(it, 200)
    }

    @Test
    fun `재고 등록에 실패한 요청을 그대로 다시 보내면 새 SKU ID로 등록한다`() {
        listOf({ addProduct() }, { addSku() }).forEach { add ->
            calls.clear()
            respond = { reply(it, 503) }
            add().andExpectError(503, "INVENTORY_UNAVAILABLE")
            respond = { reply(it, 200) }
            add().andExpect { status { isOk() } }

            assertEquals(2, calls.map { it.second }.distinct().size)
        }
    }

    @Test
    fun `입력값이 올바르지 않거나 중복이면 재고를 등록하지 않는다`() {
        addProduct(stock = 1_000_000_001).andExpectError(400, "INVALID_INPUT")
        addProduct(skuCode = "FOUNDATION-01").andExpectError(409, "DUPLICATE_SKU_CODE")
        addSku(stock = 1_000_000_001).andExpectError(400, "INVALID_INPUT")
        addSku(skuCode = "FOUNDATION-01").andExpectError(409, "DUPLICATE_SKU_CODE")
        addSku(optionValueIds = "[1]").andExpectError(409, "DUPLICATE_SKU_OPTIONS")
        addSku(optionValueIds = "[]").andExpectError(400, "INVALID_INPUT")

        assertEquals(emptyList<Pair<String, String>>(), calls)
    }

    private fun assertRolledBack(response: (HttpExchange) -> Unit) {
        val before = counts()
        respond = response

        addProduct().andExpectError(503, "INVENTORY_UNAVAILABLE")
        addSku().andExpectError(503, "INVENTORY_UNAVAILABLE")

        assertEquals(2, calls.size)
        assertEquals(before, counts())
    }

    private fun assertCalled(body: String) = assertEquals(listOf("POST /internal/inventories" to body), calls)

    private fun counts() = TABLES.map { jdbcTemplate.queryForObject("SELECT COUNT(*) FROM $it", Int::class.java) }

    private fun skuId(skuCode: String): Long? =
        jdbcTemplate.queryForObject("SELECT id FROM product_sku WHERE sku_code = ?", Long::class.java, skuCode)

    private fun addProduct(skuCode: String = "CUSHION-01", stock: Int = 50) = post(
        "/admin/products",
        """
        {"categoryId": 1, "brandId": 1, "name": "쿠션", "description": "설명", "status": "ON_SALE",
         "optionGroups": [{"name": "색상", "values": [{"name": "01호"}, {"name": "02호"}]}],
         "skus": [
            {"skuCode": "$skuCode", "price": 18000, "stock": $stock, "status": "ON_SALE", "optionValues": ["01호"]},
            {"skuCode": "CUSHION-02", "price": 18000, "stock": 0, "status": "ON_SALE", "optionValues": ["02호"]}]}
        """,
    )

    private fun addSku(skuCode: String = "FOUNDATION-02", stock: Int = 50, optionValueIds: String = "[2]") = post(
        "/admin/products/1/skus",
        """{"skuCode": "$skuCode", "price": 18000, "stock": $stock, "status": "ON_SALE", "optionValueIds": $optionValueIds}""",
    )

    private fun post(path: String, body: String): ResultActionsDsl = mockMvc.post(path) {
        contentType = MediaType.APPLICATION_JSON
        content = body
    }

    private fun ResultActionsDsl.andExpectError(status: Int, code: String) = andExpect {
        status { isEqualTo(status) }
        jsonPath("$.code") { value(code) }
    }

    companion object {
        private val TABLES =
            listOf("product_sku_option_value", "product_sku", "product_option_value", "product_option_group", "product")
        private val calls = CopyOnWriteArrayList<Pair<String, String>>()

        @Volatile
        private var respond: (HttpExchange) -> Unit = {}

        private val executor = Executors.newCachedThreadPool()

        private val server = HttpServer.create(InetSocketAddress("localhost", 0), 0).also {
            it.executor = executor
            it.createContext("/") { exchange ->
                calls += "${exchange.requestMethod} ${exchange.requestURI.path}" to
                    exchange.requestBody.readAllBytes().decodeToString()
                try {
                    respond(exchange)
                } finally {
                    exchange.close()
                }
            }
            it.start()
        }

        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13")

        @JvmStatic
        @DynamicPropertySource
        fun registerInventoryUrl(registry: DynamicPropertyRegistry) =
            registry.add("inventory.url") { "http://localhost:${server.address.port}" }

        @JvmStatic
        @AfterAll
        fun stopServer() {
            server.stop(0)
            executor.shutdownNow()
        }

        private fun reply(exchange: HttpExchange, status: Int) = exchange.sendResponseHeaders(status, -1)
    }
}
