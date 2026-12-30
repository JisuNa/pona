package com.pona.order

import com.pona.order.application.port.out.InventoryClient
import com.pona.order.application.port.out.InventoryResult
import com.pona.order.domain.model.StockItem
import com.pona.order.interfaces.scheduler.OrderStockScheduler
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.ArgumentMatchers.anyList
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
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
@MockitoBean(types = [OrderStockScheduler::class])
class OrderProductIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
) {
    @MockitoBean
    private lateinit var inventoryClient: InventoryClient

    @BeforeEach
    fun setUp() {
        listOf("order_shipping_address", "order_item", "`order`").forEach { jdbcTemplate.update("DELETE FROM $it") }
        calls.clear()
    }

    @Test
    fun `상품을 한 번 조회해 받은 정보를 주문 상품에 그대로 저장한다`() {
        given(inventoryClient.decreaseStock(anyLong(), anyItems())).willReturn(InventoryResult.DECREASED)
        respond = { reply(it, 200, SKUS) }

        create().andExpect {
            status { isOk() }
            jsonPath("$.data.totalAmount") { value(41000) }
        }

        assertEquals(listOf("POST /internal/skus/lookup" to """{"skuIds":[42,7]}"""), calls)
        val cushion = itemOf(42)
        assertEquals("CUSHION-01", cushion["sku_code"])
        assertEquals(9L, (cushion["product_id"] as Number).toLong())
        assertEquals("쿠션", cushion["product_name"])
        assertEquals("https://cdn.pona.com/9.png", cushion["product_image_url"])
        assertEquals(1L, (cushion["brand_id"] as Number).toLong())
        assertEquals("포나", cushion["brand_name"])
        assertEquals(18000L, (cushion["unit_price"] as Number).toLong())
        assertEquals(
            """[{"name": "색상", "value": "01호"}, {"name": "용량", "value": "15g"}]""",
            cushion["selected_options"],
        )
        val puff = itemOf(7)
        assertEquals(null, puff["product_image_url"])
        assertEquals(2L, (puff["brand_id"] as Number).toLong())
        assertEquals("루나", puff["brand_name"])
        assertEquals("[]", puff["selected_options"])
        assertEquals(5000L, (puff["unit_price"] as Number).toLong())
    }

    @Test
    fun `조회 결과가 빈 배열이면 판매하지 않는 상품으로 응답한다`() {
        respond = { reply(it, 200, """{"code": "200.1", "message": "ok", "data": {"items": []}}""") }

        create().andExpectError(409, "SKU_UNAVAILABLE")

        assertNotOrdered()
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "400 | {\"code\": \"INVALID_INPUT\"}",
            "404 | {}",
            "500 | {}",
            "503 | {}",
            "302 | ''",
            "200 | ''",
            "200 | not-json",
            "200 | {}",
            "200 | {\"data\": {}}",
            "200 | {\"data\": {\"items\": [{\"skuId\": 42}]}}",
        ],
    )
    fun `상품 응답이 올바르지 않으면 503을 반환하고 주문하지 않는다`(status: Int, body: String) {
        respond = { reply(it, status, body) }

        create().andExpectError(503, "PRODUCT_UNAVAILABLE")

        assertNotOrdered()
    }

    @Test
    fun `상품 응답이 끊기면 503을 반환하고 주문하지 않는다`() {
        respond = { it.close() }

        create().andExpectError(503, "PRODUCT_UNAVAILABLE")

        assertNotOrdered()
    }

    @Test
    fun `상품 응답이 3초를 넘으면 503을 반환하고 주문하지 않는다`() {
        respond = {
            Thread.sleep(4500)
            reply(it, 200, SKUS)
        }

        create().andExpectError(503, "PRODUCT_UNAVAILABLE")

        assertNotOrdered()
    }

    private fun assertNotOrdered() {
        assertEquals(1, calls.size)
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `order`", Int::class.java))
        verifyNoInteractions(inventoryClient)
    }

    private fun itemOf(skuId: Long): Map<String, Any?> =
        jdbcTemplate.queryForMap("SELECT * FROM order_item WHERE sku_id = ?", skuId)

    private fun create(): ResultActionsDsl = mockMvc.post("/orders") {
        header("X-Member-Id", 1)
        header("Idempotency-Key", "0b9f7c1e-5d0a-4c55-9d2b-3f1a2b3c4d5e")
        contentType = MediaType.APPLICATION_JSON
        content = """
            {"items": [{"skuId": 42, "quantity": 2, "expectedUnitPrice": 18000},
                       {"skuId": 7, "quantity": 1, "expectedUnitPrice": 5000}],
             "shippingAddress": {"recipientName": "홍길동", "recipientPhone": "010-0000-0000",
               "postalCode": "04524", "address": "서울특별시 중구 세종대로 110", "addressDetail": null}}
        """
    }

    private fun ResultActionsDsl.andExpectError(status: Int, code: String) = andExpect {
        status { isEqualTo(status) }
        jsonPath("$.code") { value(code) }
    }

    companion object {
        private const val SKUS = """
            {"code": "200.1", "message": "ok", "data": {"items": [
              {"skuId": 7, "onSale": true, "skuCode": "PUFF",
               "productId": 3, "productName": "퍼프", "productImageUrl": null,
               "brandId": 2, "brandName": "루나", "selectedOptions": [], "unitPrice": 5000},
              {"skuId": 42, "onSale": true, "skuCode": "CUSHION-01",
               "productId": 9, "productName": "쿠션", "productImageUrl": "https://cdn.pona.com/9.png",
               "brandId": 1, "brandName": "포나",
               "selectedOptions": [{"name": "색상", "value": "01호"}, {"name": "용량", "value": "15g"}],
               "unitPrice": 18000}
            ]}}
        """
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
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("order")

        @JvmStatic
        @DynamicPropertySource
        fun registerProductUrl(registry: DynamicPropertyRegistry) =
            registry.add("product.url") { "http://localhost:${server.address.port}" }

        @JvmStatic
        @AfterAll
        fun stopServer() {
            server.stop(0)
            executor.shutdownNow()
        }

        private fun anyItems(): List<StockItem> = anyList()

        private fun reply(exchange: HttpExchange, status: Int, body: String) {
            val bytes = body.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            if (bytes.isNotEmpty()) exchange.responseBody.write(bytes)
        }
    }
}
