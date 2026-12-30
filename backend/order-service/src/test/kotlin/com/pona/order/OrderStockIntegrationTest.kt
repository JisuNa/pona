package com.pona.order

import com.pona.order.application.OrderStockService
import com.pona.order.application.port.out.InventoryClient
import com.pona.order.application.port.out.ProductClient
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderableSku
import com.pona.order.domain.model.StockItem
import com.pona.order.domain.repository.OrderRepository
import com.pona.order.interfaces.scheduler.OrderStockScheduler
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.BDDMockito.given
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
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@MockitoBean(types = [OrderStockScheduler::class])
class OrderStockIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
    @Autowired private val orderRepository: OrderRepository,
    @Autowired private val inventoryClient: InventoryClient,
    @Autowired private val orderStockService: OrderStockService,
) {
    @MockitoBean
    private lateinit var productClient: ProductClient

    @BeforeEach
    fun setUp() {
        listOf("order_shipping_address", "order_item", "`order`").forEach { jdbcTemplate.update("DELETE FROM $it") }
        given(productClient.getSkus(listOf(42, 7))).willReturn(listOf(sku(42), sku(7)))
        calls.clear()
        respond = { reply(it, 500, "{}") }
    }

    @ParameterizedTest
    @CsvSource(
        "DECREASED, PENDING_PAYMENT",
        "REJECTED, STOCK_REJECTED",
        "RESTORED, STOCK_PENDING",
        "CANCELLED, STOCK_PENDING",
    )
    fun `주문 요청에서 받은 차감 결과를 저장하고 응답한다`(result: String, expected: String) {
        respondWith(result)

        create().andExpectStatus(expected)

        val id = orderId()
        assertEquals(expected, statusOf(id))
        assertEquals(
            listOf("/internal/orders/$id/decrease" to """{"items":[{"skuId":42,"quantity":2},{"skuId":7,"quantity":1}]}"""),
            calls,
        )
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "400 | {}",
            "404 | {}",
            "500 | {}",
            "503 | {\"code\": \"INVENTORY_NOT_READY\"}",
            "302 | ''",
            "200 | ''",
            "200 | not-json",
            "200 | {}",
            "200 | {\"data\": {}}",
            "200 | {\"data\": {\"status\": \"NEW\"}}",
        ],
    )
    fun `차감과 복구 결과를 알 수 없으면 상태를 유지한다`(status: Int, body: String) {
        respond = { reply(it, status, body) }
        addOrder(1, "RESTORE_PENDING", expired = true)

        create().andExpectStatus("STOCK_PENDING")
        orderStockService.retryStockRestores()

        assertEquals("RESTORE_PENDING", statusOf(1))
        assertEquals(2, calls.size)
    }

    @Test
    fun `차감 응답이 끊기면 같은 상품으로 다시 요청해 결제 대기로 바꾼다`() {
        respond = { it.close() }
        create().andExpectStatus("STOCK_PENDING")
        val id = orderId()
        makeRetryable(id)
        respondWith("DECREASED")

        runScheduler()

        assertEquals("PENDING_PAYMENT", statusOf(id))
        assertEquals(2, calls.size)
        assertEquals(calls[0].first, calls[1].first)
        assertEquals(itemsOf(calls[0].second), itemsOf(calls[1].second))
    }

    @Test
    fun `재고 응답이 3초를 넘으면 기다리지 않고 차감 중으로 응답한다`() {
        respond = {
            Thread.sleep(4500)
            reply(it, 200, result("DECREASED"))
        }
        val startedAt = System.nanoTime()

        create().andExpectStatus("STOCK_PENDING")

        val elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
        assertTrue(elapsed in 2900..4300, "$elapsed ms")
    }

    @Test
    fun `주문 저장 직후 멈춘 주문은 스케줄러가 차감한다`() {
        addOrder(1, "STOCK_PENDING")
        respondWith("REJECTED")

        runScheduler()

        assertEquals("STOCK_REJECTED", statusOf(1))
        assertEquals(listOf("/internal/orders/1/decrease"), calls.map { it.first })
    }

    @Test
    fun `기한이 지난 뒤 받은 차감 결과는 반영하지 않고 만료 단계에서 복구한다`() {
        respond = {
            jdbcTemplate.update("UPDATE `order` SET payment_expires_at = '2026-01-01 00:00:00'")
            reply(it, 200, result("DECREASED"))
        }
        create().andExpectStatus("STOCK_PENDING")
        val id = orderId()
        assertEquals("STOCK_PENDING", statusOf(id))
        respondWith("RESTORED")

        runScheduler()

        assertEquals("EXPIRED", statusOf(id))
        assertEquals(listOf("decrease", "restore"), calls.map { it.first.substringAfterLast('/') })
    }

    @Test
    fun `차감을 요청하는 동안 만료 처리가 끝난 주문은 다시 읽어 만료로 응답한다`() {
        respond = {
            jdbcTemplate.update("UPDATE `order` SET status = 'EXPIRED'")
            reply(it, 200, result("CANCELLED"))
        }

        create().andExpectStatus("EXPIRED")
    }

    @ParameterizedTest
    @CsvSource(
        "STOCK_PENDING, RESTORED",
        "STOCK_PENDING, CANCELLED",
        "STOCK_PENDING, REJECTED",
        "PENDING_PAYMENT, RESTORED",
    )
    fun `기한이 지난 주문은 차감하지 않고 복구한 뒤 만료한다`(status: String, result: String) {
        addOrder(1, status, expired = true)
        respond = {
            assertEquals("RESTORE_PENDING", statusOf(1))
            reply(it, 200, result(result))
        }

        runScheduler()

        assertEquals("EXPIRED", statusOf(1))
        assertEquals(listOf("/internal/orders/1/restore" to ""), calls)
    }

    @ParameterizedTest
    @ValueSource(strings = ["CONFIRMING", "PAID", "STOCK_REJECTED", "EXPIRED"])
    fun `만료 대상이 아닌 상태는 기한이 지나도 건드리지 않는다`(status: String) {
        addOrder(1, status, expired = true)

        runScheduler()

        assertEquals(status, statusOf(1))
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `복구가 실패하면 5초가 지난 뒤 다시 요청한다`() {
        addOrder(1, "PENDING_PAYMENT", expired = true)
        runScheduler()
        assertEquals("RESTORE_PENDING", statusOf(1))
        assertEquals(1, calls.size)

        makeRetryable(1)
        respondWith("RESTORED")
        runScheduler()

        assertEquals("EXPIRED", statusOf(1))
        assertEquals(2, calls.size)
    }

    @ParameterizedTest
    @CsvSource("STOCK_PENDING, false", "RESTORE_PENDING, true")
    fun `마지막 변경 후 5초가 지나지 않은 주문은 고르지도 차지하지도 않는다`(status: OrderStatus, expired: Boolean) {
        addOrder(1, status.name, expired, updatedSecondsAgo = 2)
        assertEquals(emptyList<Long>(), orderRepository.findRetryableIds(status, null, 20))
        assertFalse(orderRepository.claimRetry(1, status, null))

        makeRetryable(1)
        assertEquals(listOf(1L), orderRepository.findRetryableIds(status, null, 20))
        assertTrue(orderRepository.claimRetry(1, status, null))
        assertFalse(orderRepository.claimRetry(1, status, null))
    }

    @Test
    fun `결제 기한과 같은 시각부터 만료로 본다`() {
        addOrder(1, "STOCK_PENDING")
        val expiresAt = Instant.parse("2027-03-01T00:00:00.000001Z")
        val before = expiresAt.minusNanos(1000)
        jdbcTemplate.update("UPDATE `order` SET payment_expires_at = '2027-03-01 00:00:00.000001', updated_at = updated_at")

        assertEquals(emptyList<Long>(), orderRepository.findExpiredIds(before, 20))
        assertFalse(orderRepository.updateExpiredToRestorePending(1, before))
        assertEquals(listOf(1L), orderRepository.findRetryableIds(OrderStatus.STOCK_PENDING, before, 20))

        assertEquals(listOf(1L), orderRepository.findExpiredIds(expiresAt, 20))
        assertEquals(emptyList<Long>(), orderRepository.findRetryableIds(OrderStatus.STOCK_PENDING, expiresAt, 20))
        assertFalse(orderRepository.claimRetry(1, OrderStatus.STOCK_PENDING, expiresAt))
        assertFalse(orderRepository.updateStatus(1, OrderStatus.STOCK_PENDING, OrderStatus.PENDING_PAYMENT, expiresAt))

        assertTrue(orderRepository.claimRetry(1, OrderStatus.STOCK_PENDING, before))
        assertTrue(orderRepository.updateStatus(1, OrderStatus.STOCK_PENDING, OrderStatus.PENDING_PAYMENT, before))
        assertTrue(orderRepository.updateExpiredToRestorePending(1, expiresAt))
    }

    @Test
    fun `고른 뒤 차지하기 전에 기한이 지나면 차감하지 않는다`() {
        addOrder(1, "STOCK_PENDING")
        val expiring = object : OrderRepository by orderRepository {
            override fun findRetryableIds(status: OrderStatus, expiresAfter: Instant?, limit: Long): List<Long> =
                orderRepository.findRetryableIds(status, expiresAfter, limit).also {
                    jdbcTemplate.update(
                        "UPDATE `order` SET payment_expires_at = '2026-01-01 00:00:00', updated_at = updated_at",
                    )
                }
        }

        OrderStockService(expiring, inventoryClient).retryStockDecreases()

        assertEquals("STOCK_PENDING", statusOf(1))
        assertTrue(calls.isEmpty())
    }

    @ParameterizedTest
    @CsvSource(
        "STOCK_PENDING, false, DECREASED, PENDING_PAYMENT",
        "RESTORE_PENDING, true, RESTORED, EXPIRED",
        "PENDING_PAYMENT, true, RESTORED, EXPIRED",
    )
    fun `두 서버가 같은 주문을 동시에 골라도 한 서버만 요청한다`(
        status: String,
        expired: Boolean,
        result: String,
        expected: String,
    ) {
        addOrder(1, status, expired)
        respond = {
            Thread.sleep(500)
            reply(it, 200, result(result))
        }
        val barrier = CyclicBarrier(2)
        val overlapping = object : OrderRepository by orderRepository {
            override fun findExpiredIds(now: Instant, limit: Long): List<Long> =
                orderRepository.findExpiredIds(now, limit).also { barrier.await(10, TimeUnit.SECONDS) }

            override fun findRetryableIds(status: OrderStatus, expiresAfter: Instant?, limit: Long): List<Long> =
                orderRepository.findRetryableIds(status, expiresAfter, limit).also { barrier.await(10, TimeUnit.SECONDS) }
        }

        Executors.newFixedThreadPool(2).use { executor ->
            List(2) {
                CompletableFuture.runAsync(
                    { OrderStockScheduler(OrderStockService(overlapping, inventoryClient)).processOrderStocks() },
                    executor,
                )
            }.forEach { it.join() }
        }

        assertEquals(expected, statusOf(1))
        assertEquals(1, calls.size)
    }

    @Test
    fun `한 주문의 재고 요청이 실패해도 다음 주문을 처리하고 실패한 주문은 뒤로 밀린다`() {
        addOrder(1, "STOCK_PENDING", updatedSecondsAgo = 20)
        addOrder(2, "STOCK_PENDING", updatedSecondsAgo = 10)
        respond = {
            if (it.requestURI.path.contains("/1/")) reply(it, 500, "{}") else reply(it, 200, result("DECREASED"))
        }

        runScheduler()

        assertEquals("STOCK_PENDING", statusOf(1))
        assertEquals("PENDING_PAYMENT", statusOf(2))
        assertEquals(listOf("/internal/orders/1/decrease", "/internal/orders/2/decrease"), calls.map { it.first })
        assertFalse(orderRepository.claimRetry(1, OrderStatus.STOCK_PENDING, null))
    }

    @Test
    fun `한 주문에서 예외가 나도 다음 주문을 처리한다`() {
        addOrder(1, "STOCK_PENDING", updatedSecondsAgo = 20)
        addOrder(2, "STOCK_PENDING", updatedSecondsAgo = 10)
        respondWith("DECREASED")
        val failing = object : OrderRepository by orderRepository {
            override fun findStockItems(id: Long): List<StockItem> {
                check(id != 1L) { "조회 실패" }
                return orderRepository.findStockItems(id)
            }
        }

        OrderStockService(failing, inventoryClient).retryStockDecreases()

        assertEquals("STOCK_PENDING", statusOf(1))
        assertEquals("PENDING_PAYMENT", statusOf(2))
    }

    @Test
    fun `오래된 순서로 20건씩 처리하고 계속 실패하는 주문이 다음 주문을 막지 않는다`() {
        (1L..21L).forEach { addOrder(it, "RESTORE_PENDING", expired = true, updatedSecondsAgo = 100 - it.toInt()) }

        runScheduler()
        assertEquals((1L..20L).map { "/internal/orders/$it/restore" }, calls.map { it.first })

        calls.clear()
        respond = {
            if (it.requestURI.path.contains("/21/")) reply(it, 200, result("RESTORED")) else reply(it, 500, "{}")
        }
        jdbcTemplate.update("UPDATE `order` SET updated_at = updated_at - INTERVAL 5 SECOND")
        runScheduler()

        assertEquals("/internal/orders/21/restore", calls.first().first)
        assertEquals("EXPIRED", statusOf(21))
    }

    private fun runScheduler() = OrderStockScheduler(orderStockService).processOrderStocks()

    private fun addOrder(id: Long, status: String, expired: Boolean = false, updatedSecondsAgo: Int = 10) {
        jdbcTemplate.update(
            """
            INSERT INTO `order` (id, member_id, idempotency_key, total_amount, status, payment_expires_at, updated_at)
            VALUES (?, 1, ?, 1000, ?, UTC_TIMESTAMP(6) + INTERVAL ? MINUTE, CURRENT_TIMESTAMP(6) - INTERVAL ? SECOND)
            """,
            id, "key-$id", status, if (expired) -1 else 10, updatedSecondsAgo,
        )
        jdbcTemplate.update(
            """
            INSERT INTO order_item (order_id, sku_id, sku_code, product_id, product_name, brand_id, brand_name,
                                    selected_options, unit_price, quantity)
            VALUES (?, 7, 'SKU-7', 3, '립밤', 1, '포나', '[]', 1000, 1)
            """,
            id,
        )
    }

    private fun makeRetryable(id: Long) =
        jdbcTemplate.update("UPDATE `order` SET updated_at = CURRENT_TIMESTAMP(6) - INTERVAL 5 SECOND WHERE id = ?", id)

    private fun orderId(): Long = checkNotNull(
        jdbcTemplate.queryForObject("SELECT id FROM `order` WHERE idempotency_key = ?", Long::class.java, KEY),
    )

    private fun statusOf(id: Long): String? =
        jdbcTemplate.queryForObject("SELECT status FROM `order` WHERE id = ?", String::class.java, id)

    private fun create(): ResultActionsDsl = mockMvc.post("/orders") {
        header("X-Member-Id", 1)
        header("Idempotency-Key", KEY)
        contentType = MediaType.APPLICATION_JSON
        content = """
            {"items": [{"skuId": 42, "quantity": 2, "expectedUnitPrice": 18000},
                       {"skuId": 7, "quantity": 1, "expectedUnitPrice": 18000}],
             "shippingAddress": {"recipientName": "홍길동", "recipientPhone": "010-0000-0000",
               "postalCode": "04524", "address": "서울특별시 중구 세종대로 110", "addressDetail": null}}
        """
    }

    private fun ResultActionsDsl.andExpectStatus(expected: String) = andExpect {
        status { isOk() }
        jsonPath("$.data.status") { value(expected) }
    }

    companion object {
        private const val KEY = "0b9f7c1e-5d0a-4c55-9d2b-3f1a2b3c4d5e"
        private val ITEM = Regex("""\{"skuId":\d+,"quantity":\d+}""")
        private val calls = CopyOnWriteArrayList<Pair<String, String>>()

        @Volatile
        private var respond: (HttpExchange) -> Unit = {}

        private val executor = Executors.newCachedThreadPool()

        private val server = HttpServer.create(InetSocketAddress("localhost", 0), 0).also {
            it.executor = executor
            it.createContext("/") { exchange ->
                calls += exchange.requestURI.path to exchange.requestBody.readAllBytes().decodeToString()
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
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("order").withCommand("--default-time-zone=+09:00")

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

        private fun sku(id: Long) =
            OrderableSku(id, true, "SKU-$id", 3, "상품 $id", null, 1, "포나", emptyList(), 18000)

        private fun respondWith(status: String) {
            respond = { reply(it, 200, result(status)) }
        }

        private fun result(status: String) = """{"code": "200.1", "message": "ok", "data": {"status": "$status"}}"""

        private fun itemsOf(body: String): Set<String> = ITEM.findAll(body).map { it.value }.toSet()

        private fun reply(exchange: HttpExchange, status: Int, body: String) {
            val bytes = body.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            if (bytes.isNotEmpty()) exchange.responseBody.write(bytes)
        }
    }
}
