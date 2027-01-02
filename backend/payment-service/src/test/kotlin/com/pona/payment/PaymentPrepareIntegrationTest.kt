package com.pona.payment

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import com.zaxxer.hikari.HikariDataSource
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

@SpringBootTest(properties = ["TOSS_SECRET_KEY=test_sk"])
@AutoConfigureMockMvc
@Testcontainers
class PaymentPrepareIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
    @Autowired private val dataSource: HikariDataSource,
) {
    @BeforeEach
    fun setUp() {
        jdbcTemplate.update("DELETE FROM payment")
        calls.clear()
    }

    @Test
    fun `결제 대기 주문이면 주문 금액으로 결제를 저장하고 저장한 값을 반환한다`() {
        var connectionsDuringCall = -1
        respond = {
            connectionsDuringCall = dataSource.hikariPoolMXBean.activeConnections
            reply(it, 200, order("PENDING_PAYMENT"))
        }

        val result = prepare()

        val payment = jdbcTemplate.queryForList("SELECT * FROM payment").single()
        result.andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {"code": "200.1", "message": "ok", "data": {
                      "pgOrderId": "${payment["pg_order_id"]}", "amount": 39000, "orderName": "쿠션 외 1건"}}
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }
        assertEquals(listOf("GET /orders/10 7"), calls)
        assertEquals(0, connectionsDuringCall)
        assertEquals(10L, (payment["order_id"] as Number).toLong())
        assertEquals(7L, (payment["member_id"] as Number).toLong())
        assertEquals("TOSS", payment["pg_provider"])
        assertEquals(7, UUID.fromString(payment["pg_order_id"] as String).version())
        assertEquals(39000L, (payment["amount"] as Number).toLong())
        assertEquals("READY", payment["status"])
    }

    @Test
    fun `같은 주문으로 두 번 요청하면 토스 주문번호가 다른 결제를 두 건 저장한다`() {
        respond = { reply(it, 200, order("PENDING_PAYMENT")) }

        repeat(2) { prepare().andExpect { status { isOk() } } }

        val pgOrderIds = jdbcTemplate.queryForList("SELECT pg_order_id FROM payment", String::class.java)
        assertEquals(2, pgOrderIds.size)
        assertEquals(2, pgOrderIds.toSet().size)
    }

    @ParameterizedTest
    @ValueSource(strings = ["STOCK_PENDING", "STOCK_REJECTED", "CONFIRMING", "PAID", "EXPIRED"])
    fun `결제 대기 상태가 아니면 409를 반환한다`(status: String) {
        respond = { reply(it, 200, order(status)) }

        expectNotPrepared(409, "ORDER_NOT_PAYABLE")
    }

    @Test
    fun `주문을 찾을 수 없으면 404를 반환한다`() {
        respond = { reply(it, 404, """{"code": "ORDER_NOT_FOUND"}""") }

        expectNotPrepared(404, "ORDER_NOT_FOUND")
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "400 | {\"code\": \"INVALID_INPUT\"}",
            "500 | {}",
            "503 | {}",
            "302 | ''",
            "200 | ''",
            "200 | not-json",
            "200 | {}",
            "200 | {\"data\": {\"id\": 10, \"status\": \"UNKNOWN\", \"totalAmount\": 1, \"items\": [{\"skuId\": 7, \"productName\": \"쿠션\"}]}}",
            "200 | {\"data\": {\"id\": 10, \"status\": \"PENDING_PAYMENT\", \"items\": [{\"skuId\": 7, \"productName\": \"쿠션\"}]}}",
            "200 | {\"data\": {\"id\": 10, \"status\": \"PENDING_PAYMENT\", \"totalAmount\": 0, \"items\": [{\"skuId\": 7, \"productName\": \"쿠션\"}]}}",
            "200 | {\"data\": {\"id\": 10, \"status\": \"PENDING_PAYMENT\", \"totalAmount\": 1, \"items\": []}}",
            "200 | {\"data\": {\"id\": 11, \"status\": \"PENDING_PAYMENT\", \"totalAmount\": 1, \"items\": [{\"skuId\": 7, \"productName\": \"쿠션\"}]}}",
            "200 | {\"data\": {\"status\": \"PENDING_PAYMENT\", \"totalAmount\": 1, \"items\": [{\"skuId\": 7, \"productName\": \"쿠션\"}]}}",
        ],
    )
    fun `주문 응답이 올바르지 않으면 503을 반환한다`(status: Int, body: String) {
        respond = { reply(it, status, body) }

        expectNotPrepared(503, "ORDER_UNAVAILABLE")
    }

    @Test
    fun `주문 응답이 끊기면 503을 반환한다`() {
        respond = { it.close() }

        expectNotPrepared(503, "ORDER_UNAVAILABLE")
    }

    @Test
    fun `주문 응답이 3초를 넘으면 503을 반환한다`() {
        respond = {
            Thread.sleep(4500)
            reply(it, 200, order("PENDING_PAYMENT"))
        }

        expectNotPrepared(503, "ORDER_UNAVAILABLE")
    }

    private fun prepare(): ResultActionsDsl = mockMvc.post("/payments") {
        header("X-Member-Id", 7)
        contentType = MediaType.APPLICATION_JSON
        content = """{"orderId": 10}"""
    }

    private fun expectNotPrepared(status: Int, code: String) {
        prepare().andExpect {
            status { isEqualTo(status) }
            jsonPath("$.code") { value(code) }
            jsonPath("$.status") { value(status) }
        }
        assertEquals(1, calls.size)
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payment", Int::class.java))
    }

    companion object {
        private val calls = CopyOnWriteArrayList<String>()

        @Volatile
        private var respond: (HttpExchange) -> Unit = {}

        private val executor = Executors.newCachedThreadPool()

        private val server = HttpServer.create(InetSocketAddress("localhost", 0), 0).also {
            it.executor = executor
            it.createContext("/") { exchange ->
                calls += "${exchange.requestMethod} ${exchange.requestURI.path} " +
                    exchange.requestHeaders.getFirst("X-Member-Id")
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
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("payment")

        @JvmStatic
        @DynamicPropertySource
        fun registerOrderUrl(registry: DynamicPropertyRegistry) =
            registry.add("order.url") { "http://localhost:${server.address.port}" }

        @JvmStatic
        @AfterAll
        fun stopServer() {
            server.stop(0)
            executor.shutdownNow()
        }

        private fun order(status: String) = """
            {"code": "200.1", "message": "ok", "data": {
              "id": 10, "status": "$status", "totalAmount": 39000,
              "paymentExpiresAt": "2027-01-01T00:15:00Z", "createdAt": "2027-01-01T00:00:00Z",
              "items": [
                {"skuId": 7, "productId": 9, "productName": "쿠션", "productImageUrl": null,
                 "brandId": 1, "brandName": "포나", "selectedOptions": [], "unitPrice": 18000, "quantity": 2},
                {"skuId": 42, "productId": 3, "productName": "퍼프", "productImageUrl": null,
                 "brandId": 2, "brandName": "루나", "selectedOptions": [], "unitPrice": 5000, "quantity": 1}],
              "shippingAddress": {"recipientName": "홍길동", "recipientPhone": "010-0000-0000",
                "postalCode": "04524", "address": "서울특별시 중구 세종대로 110", "addressDetail": null}}}
        """

        private fun reply(exchange: HttpExchange, status: Int, body: String) {
            val bytes = body.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            if (bytes.isNotEmpty()) exchange.responseBody.write(bytes)
        }
    }
}
