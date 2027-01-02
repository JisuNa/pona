package com.pona.order

import com.pona.order.application.OrderPaymentService
import com.pona.order.application.OrderStockService
import com.pona.order.application.port.out.InventoryClient
import com.pona.order.application.port.out.InventoryResult
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.model.PaymentResult
import com.pona.order.domain.repository.OrderRepository
import com.pona.order.interfaces.scheduler.OrderStockScheduler
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.dao.CannotAcquireLockException
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.springframework.transaction.support.TransactionTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.concurrent.Callable
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension::class)
@MockitoBean(types = [OrderStockScheduler::class])
class OrderPaymentIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
    @Autowired private val transactionTemplate: TransactionTemplate,
    @Autowired private val orderRepository: OrderRepository,
    @Autowired private val orderPaymentService: OrderPaymentService,
    @Autowired private val orderStockService: OrderStockService,
) {
    @MockitoBean
    private lateinit var inventoryClient: InventoryClient

    @BeforeEach
    fun setUp() {
        listOf("order_item", "`order`").forEach { jdbcTemplate.update("DELETE FROM $it") }
    }

    @ParameterizedTest
    @CsvSource(
        "PENDING_PAYMENT, , false, 200 CONFIRMING, CONFIRMING 71",
        "PENDING_PAYMENT, , true, 409 PAYMENT_START_REJECTED, PENDING_PAYMENT null",
        "CONFIRMING, 71, false, 200 CONFIRMING, CONFIRMING 71",
        "CONFIRMING, 71, true, 200 CONFIRMING, CONFIRMING 71",
        "CONFIRMING, 72, false, 409 PAYMENT_START_RETRY, CONFIRMING 72",
        "CONFIRMING, 72, true, 409 PAYMENT_START_RETRY, CONFIRMING 72",
        "PAID, 71, false, 409 PAYMENT_START_REJECTED, PAID 71",
        "PAID, 72, false, 409 PAYMENT_START_REJECTED, PAID 72",
        "STOCK_PENDING, , false, 409 PAYMENT_START_REJECTED, STOCK_PENDING null",
        "STOCK_REJECTED, , false, 409 PAYMENT_START_REJECTED, STOCK_REJECTED null",
        "RESTORE_PENDING, , true, 409 PAYMENT_START_REJECTED, RESTORE_PENDING null",
        "EXPIRED, , true, 409 PAYMENT_START_REJECTED, EXPIRED null",
    )
    fun `승인 시작은 저장된 주문 상태에 따라 응답하고 저장한다`(
        status: String,
        paymentId: Long?,
        expired: Boolean,
        response: String,
        saved: String,
    ) {
        addOrder(status, paymentId, expired)

        assertEquals(response, start(71).summary())
        assertEquals(saved, savedOrder())
    }

    @ParameterizedTest
    @CsvSource(
        "CONFIRMING, 71, DONE, 200 200.1, PAID 71",
        "CONFIRMING, 71, FAILED, 200 200.1, PENDING_PAYMENT null",
        "CONFIRMING, 72, DONE, 409 PAYMENT_RESULT_CONFLICT, CONFIRMING 72",
        "CONFIRMING, 72, FAILED, 200 200.1, CONFIRMING 72",
        "PAID, 71, DONE, 200 200.1, PAID 71",
        "PAID, 71, FAILED, 409 PAYMENT_RESULT_CONFLICT, PAID 71",
        "PAID, 72, DONE, 409 PAYMENT_RESULT_CONFLICT, PAID 72",
        "PAID, 72, FAILED, 200 200.1, PAID 72",
        "STOCK_PENDING, , DONE, 409 PAYMENT_RESULT_CONFLICT, STOCK_PENDING null",
        "STOCK_PENDING, , FAILED, 200 200.1, STOCK_PENDING null",
        "STOCK_REJECTED, , DONE, 409 PAYMENT_RESULT_CONFLICT, STOCK_REJECTED null",
        "STOCK_REJECTED, , FAILED, 200 200.1, STOCK_REJECTED null",
        "PENDING_PAYMENT, , DONE, 409 PAYMENT_RESULT_CONFLICT, PENDING_PAYMENT null",
        "PENDING_PAYMENT, , FAILED, 200 200.1, PENDING_PAYMENT null",
        "RESTORE_PENDING, , DONE, 409 PAYMENT_RESULT_CONFLICT, RESTORE_PENDING null",
        "RESTORE_PENDING, , FAILED, 200 200.1, RESTORE_PENDING null",
        "EXPIRED, , DONE, 409 PAYMENT_RESULT_CONFLICT, EXPIRED null",
        "EXPIRED, , FAILED, 200 200.1, EXPIRED null",
    )
    fun `확정 결과는 기한과 관계없이 저장된 주문 상태에 따라 응답하고 저장한다`(
        status: String,
        paymentId: Long?,
        result: String,
        response: String,
        saved: String,
    ) {
        listOf(false, true).forEach { expired ->
            setUp()
            addOrder(status, paymentId, expired)

            assertEquals(response, result(71, result).summary())
            assertEquals(saved, savedOrder())
        }
    }

    @Test
    fun `성공 응답과 에러 응답은 명세와 같다`() {
        addOrder("PENDING_PAYMENT")

        start(71).andExpectJson("""{"code": "200.1", "message": "ok", "data": {"status": "CONFIRMING"}}""")
        result(71, "DONE").andExpectJson("""{"code": "200.1", "message": "ok"}""")
        val notFound = """{"code": "ORDER_NOT_FOUND", "message": "주문을 찾을 수 없습니다", "status": 404}"""
        listOf(post("/internal/orders/2/payments/71/start"), post("/internal/orders/2/payments/71/result", DONE)).forEach {
            it.andExpect { status { isNotFound() } }.andExpectJson(notFound)
        }
    }

    @Test
    fun `결과가 충돌하면 대조할 값을 오류 로그에 남긴다`(output: CapturedOutput) {
        addOrder("CONFIRMING", 72)

        result(71, "DONE")

        val line = output.out.lines().single { "결제 결과가 주문과 충돌합니다" in it }
        assertTrue("ERROR" in line, line)
        assertTrue("주문 ID: 1, 요청한 결제 ID: 71, 저장된 결제 ID: 72, 주문 상태: CONFIRMING" in line, line)
    }

    @ParameterizedTest
    @ValueSource(strings = ["abc", "0", "-1", "1.5", "0x1", "9223372036854775808"])
    fun `경로의 ID가 1 이상의 정수가 아니면 400을 반환한다`(id: String) {
        listOf("$id/payments/71", "1/payments/$id").forEach {
            assertEquals("400 INVALID_INPUT", post("/internal/orders/$it/start").summary())
            assertEquals("400 INVALID_INPUT", post("/internal/orders/$it/result", DONE).summary())
        }
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "{", "{}", """{"status": null}""", """{"status": ""}""", """{"status": "READY"}""",
            """{"status": "done"}""", """{"status": 0}""", """{"status": "0"}""",
        ],
    )
    fun `결과 본문이 올바르지 않으면 400을 반환하고 주문을 바꾸지 않는다`(body: String) {
        addOrder("CONFIRMING", 71)

        assertEquals("400 INVALID_INPUT", post(RESULT_PATH, body).summary())
        assertEquals("CONFIRMING 71", savedOrder())
    }

    @Test
    fun `결과의 Content-Type이 JSON이 아니거나 없으면 400을 반환한다`() {
        assertEquals("400 INVALID_INPUT", post(RESULT_PATH, DONE, MediaType.TEXT_PLAIN).summary())
        assertEquals("400 INVALID_INPUT", post(RESULT_PATH, DONE, null).summary())
    }

    @ParameterizedTest
    @CsvSource("false, CONFIRMING 71", "true, PAID 71")
    fun `승인 중이거나 완료된 주문은 기한이 지나도 만료하지 않는다`(done: Boolean, saved: String) {
        addOrder("PENDING_PAYMENT")
        start(71)
        if (done) result(71, "DONE")
        expireAt(Instant.now())

        orderStockService.expireOrders()

        assertEquals(saved, savedOrder())
        verifyNoInteractions(inventoryClient)
    }

    @Test
    fun `기한이 지난 뒤 실패를 반영한 주문은 만료 처리로 재고를 복구한다`() {
        given(inventoryClient.restoreStock(1)).willReturn(InventoryResult.RESTORED)
        addOrder("PENDING_PAYMENT")
        start(71)
        expireAt(Instant.now())
        result(71, "FAILED")
        assertEquals("PENDING_PAYMENT null", savedOrder())

        orderStockService.expireOrders()

        assertEquals("EXPIRED null", savedOrder())
        verify(inventoryClient).restoreStock(1)
    }

    @Test
    fun `실패를 반영한 뒤 기한 전에 같은 결제의 시작이 늦게 오면 다시 승인 중이 된다`() {
        addOrder("PENDING_PAYMENT")
        start(71)
        result(71, "FAILED")
        assertEquals("PENDING_PAYMENT null", savedOrder())

        assertEquals("200 CONFIRMING", start(71).summary())
        assertEquals("CONFIRMING 71", savedOrder())
    }

    @Test
    fun `새 결제가 승인 중이면 이전 결제의 결과가 와도 유지한다`() {
        addOrder("PENDING_PAYMENT")
        start(71)
        result(71, "FAILED")
        start(72)

        listOf("FAILED", "DONE").forEach {
            result(71, it)
            assertEquals("CONFIRMING 72", savedOrder())
        }
    }

    @Test
    fun `같은 결제의 시작이 동시에 와도 모두 성공하고 결제 ID를 유지한다`() {
        addOrder("PENDING_PAYMENT")

        val responses = requestWhileLocked({ start(71).summary() }, { start(71).summary() })

        assertEquals(listOf("200 CONFIRMING", "200 CONFIRMING"), responses)
        assertEquals("CONFIRMING 71", savedOrder())
    }

    @Test
    fun `서로 다른 결제의 시작이 동시에 오면 한 건만 성공하고 그 결제 ID만 남는다`() {
        addOrder("PENDING_PAYMENT")

        val responses = requestWhileLocked({ start(71).summary() }, { start(72).summary() })

        assertEquals(setOf("200 CONFIRMING", "409 PAYMENT_START_RETRY"), responses.toSet())
        assertEquals("CONFIRMING ${71 + responses.indexOf("200 CONFIRMING")}", savedOrder())
    }

    @ParameterizedTest
    @CsvSource(
        "PENDING_PAYMENT, , 409 PAYMENT_START_REJECTED, PENDING_PAYMENT null",
        "CONFIRMING, 71, 200 CONFIRMING, CONFIRMING 71",
        "CONFIRMING, 72, 409 PAYMENT_START_RETRY, CONFIRMING 72",
    )
    fun `잠금을 기다리는 동안 기한이 지나면 잠금을 얻었을 때의 상태로 판정한다`(
        status: String,
        paymentId: Long?,
        response: String,
        saved: String,
    ) {
        addOrder("PENDING_PAYMENT")

        val responses = requestWhileLocked({ start(71).summary() }) {
            jdbcTemplate.update("UPDATE `order` SET status = ?, payment_id = ?", status, paymentId)
            expireAt(Instant.now())
        }

        assertEquals(listOf(response), responses)
        assertEquals(saved, savedOrder())
    }

    @Test
    fun `결과가 잠금을 기다리는 동안 새 결제가 시작되면 새 결제를 유지한다`() {
        addOrder("CONFIRMING", 71)

        val responses = requestWhileLocked({ result(71, "DONE").summary() }) {
            jdbcTemplate.update("UPDATE `order` SET payment_id = 72")
        }

        assertEquals(listOf("409 PAYMENT_RESULT_CONFLICT"), responses)
        assertEquals("CONFIRMING 72", savedOrder())
    }

    @Test
    fun `만료 처리가 먼저 잠그면 기다리던 시작을 거절한다`() {
        addOrder("PENDING_PAYMENT")

        val responses = requestWhileLocked({ start(71).summary() }) {
            assertTrue(orderRepository.updateExpiredToRestorePending(1, AFTER_EXPIRATION))
        }

        assertEquals(listOf("409 PAYMENT_START_REJECTED"), responses)
        assertEquals("RESTORE_PENDING null", savedOrder())
    }

    @Test
    fun `시작이 먼저 잠그면 기다리던 만료 처리는 주문을 바꾸지 않는다`() {
        addOrder("PENDING_PAYMENT")

        val expired = requestWhileLocked({ orderRepository.updateExpiredToRestorePending(1, AFTER_EXPIRATION) }) {
            assertEquals(OrderStatus.CONFIRMING, orderPaymentService.startPayment(1, 71))
        }

        assertFalse(expired.single())
        assertEquals("CONFIRMING 71", savedOrder())
    }

    @Test
    fun `같은 트랜잭션에서 먼저 읽은 주문이 있어도 잠근 행의 최신 값으로 판정한다`() {
        addOrder("STOCK_PENDING")

        transactionTemplate.executeWithoutResult {
            assertEquals(OrderStatus.STOCK_PENDING, orderRepository.findAll(1, null, null, PageQuery(0, 20)).items.single().summary.status)
            CompletableFuture.runAsync { jdbcTemplate.update("UPDATE `order` SET status = 'PENDING_PAYMENT'") }
                .get(10, TimeUnit.SECONDS)
            orderPaymentService.startPayment(1, 71)
        }

        assertEquals("CONFIRMING 71", savedOrder())
    }

    @Test
    fun `잠금을 2초 안에 얻지 못하면 주문을 바꾸지 않고 실패한다`() {
        addOrder("CONFIRMING", 71)

        transactionTemplate.executeWithoutResult {
            jdbcTemplate.queryForList("SELECT id FROM `order` WHERE id = 1 FOR UPDATE")
            val failure = assertThrows(ExecutionException::class.java) {
                CompletableFuture.runAsync { orderPaymentService.applyPaymentResult(1, 71, PaymentResult.DONE) }
                    .get(3, TimeUnit.SECONDS)
            }
            assertInstanceOf(CannotAcquireLockException::class.java, failure.cause)
        }

        assertEquals("CONFIRMING 71", savedOrder())
    }

    private fun <T> requestWhileLocked(vararg requests: () -> T, change: () -> Unit = {}): List<T> =
        Executors.newFixedThreadPool(requests.size).use { executor ->
            checkNotNull(
                transactionTemplate.execute {
                    jdbcTemplate.queryForList("SELECT id FROM `order` WHERE id = 1 FOR UPDATE")
                    val futures = requests.map { executor.submit(Callable { it() }) }
                    awaitLockWaits(requests.size)
                    change()
                    futures
                },
            ).map { it.get(10, TimeUnit.SECONDS) }
        }

    private fun awaitLockWaits(count: Int) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (currentLockWaits() < count) {
            check(System.nanoTime() < deadline) { "잠금 대기가 시작되지 않았습니다" }
            Thread.sleep(10)
        }
    }

    private fun currentLockWaits(): Int = checkNotNull(
        jdbcTemplate.queryForObject("SHOW GLOBAL STATUS LIKE 'Innodb_row_lock_current_waits'") { rs, _ -> rs.getInt("Value") },
    )

    private fun addOrder(status: String, paymentId: Long? = null, expired: Boolean = false) {
        jdbcTemplate.update(
            """
            INSERT INTO `order` (id, member_id, idempotency_key, total_amount, status, payment_id, payment_expires_at)
            VALUES (1, 1, 'key-1', 1000, ?, ?, ?)
            """,
            status, paymentId, utc(Instant.now().plusSeconds(if (expired) -60 else 600)),
        )
        jdbcTemplate.update(
            """
            INSERT INTO order_item (order_id, sku_id, sku_code, product_id, product_name, brand_id, brand_name,
                                    selected_options, unit_price, quantity)
            VALUES (1, 7, 'SKU-7', 3, '립밤', 1, '포나', '[]', 1000, 1)
            """,
        )
    }

    private fun expireAt(expiresAt: Instant) =
        jdbcTemplate.update("UPDATE `order` SET payment_expires_at = ?", utc(expiresAt))

    private fun utc(instant: Instant): LocalDateTime =
        LocalDateTime.ofInstant(instant.truncatedTo(ChronoUnit.MICROS), ZoneOffset.UTC)

    private fun savedOrder(): String? = jdbcTemplate.queryForObject(
        "SELECT CONCAT(status, ' ', IFNULL(payment_id, 'null')) FROM `order` WHERE id = 1",
        String::class.java,
    )

    private fun start(paymentId: Long): ResultActionsDsl = post("/internal/orders/1/payments/$paymentId/start")

    private fun result(paymentId: Long, status: String): ResultActionsDsl =
        post("/internal/orders/1/payments/$paymentId/result", """{"status": "$status"}""")

    private fun post(path: String, body: String? = null, type: MediaType? = MediaType.APPLICATION_JSON): ResultActionsDsl =
        mockMvc.post(path) {
            if (body != null) {
                contentType = type
                content = body
            }
        }

    private fun ResultActionsDsl.andExpectJson(expected: String) =
        andExpect { content { json(expected, JsonCompareMode.STRICT) } }

    private fun ResultActionsDsl.summary(): String {
        val response = andReturn().response
        val value = Regex(""""status":"(\w+)"""").find(response.contentAsString)
            ?: Regex(""""code":"([\w.]+)"""").find(response.contentAsString)
        return "${response.status} ${value?.groupValues?.get(1)}"
    }

    companion object {
        private const val RESULT_PATH = "/internal/orders/1/payments/71/result"
        private const val DONE = """{"status": "DONE"}"""
        private val AFTER_EXPIRATION = Instant.parse("2100-01-01T00:00:00Z")

        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("order").withCommand("--default-time-zone=+09:00")
    }
}
