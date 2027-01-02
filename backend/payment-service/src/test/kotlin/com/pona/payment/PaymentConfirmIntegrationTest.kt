package com.pona.payment

import com.pona.payment.domain.exception.BaseException
import com.pona.payment.domain.repository.PaymentRepository
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import com.zaxxer.hikari.HikariDataSource
import jakarta.servlet.ServletException
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.dao.DataIntegrityViolationException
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
import tools.jackson.databind.json.JsonMapper
import java.net.InetSocketAddress
import java.util.Base64
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

@SpringBootTest(properties = ["TOSS_SECRET_KEY=$SECRET_KEY", "toss.read-timeout=5s"])
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension::class)
class PaymentConfirmIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
    @Autowired private val dataSource: HikariDataSource,
    @Autowired private val paymentRepository: PaymentRepository,
) {
    private val pgOrderId = UUID.randomUUID().toString()

    @BeforeEach
    fun setUp() {
        jdbcTemplate.update("DELETE FROM ledger_detail")
        jdbcTemplate.update("DELETE FROM ledger_transaction")
        jdbcTemplate.update("DELETE FROM payment")
        addPayment(pgOrderId)
        calls.clear()
        respondStart = { reply(it, 200, STARTED) }
        respondToss = { reply(it, 200, approval(pgOrderId)) }
        respondResult = { reply(it, 200, OK) }
    }

    @Test
    fun `승인되면 결제와 원장을 저장하고 주문에 결과를 전달한다`() {
        val connections = CopyOnWriteArrayList<Int>()
        respondStart = {
            connections += dataSource.hikariPoolMXBean.activeConnections
            reply(it, 200, STARTED)
        }
        respondToss = {
            connections += dataSource.hikariPoolMXBean.activeConnections
            reply(it, 200, approval(pgOrderId))
        }
        respondResult = {
            connections += dataSource.hikariPoolMXBean.activeConnections
            reply(it, 200, OK)
        }

        confirm().andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {"code": "200.1", "message": "ok", "data": {"orderId": 10, "status": "DONE", "failureCode": null}}
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }

        val paymentId = paymentId(pgOrderId)
        assertEquals(listOf(0, 0, 0), connections)
        assertEquals(
            listOf(
                "POST /internal/orders/10/payments/$paymentId/start",
                "POST /v1/payments/confirm",
                "POST /internal/orders/10/payments/$paymentId/result",
            ),
            calls.map { it.target },
        )
        val toss = calls[1]
        assertEquals("Basic $ENCODED_SECRET_KEY", toss.headers["Authorization"])
        assertEquals("application/json", toss.headers["Content-type"])
        assertEquals(pgOrderId, toss.headers["Idempotency-key"])
        assertEquals(
            jsonMapper.readTree("""{"paymentKey": "$PAYMENT_KEY", "orderId": "$pgOrderId", "amount": 41000}"""),
            jsonMapper.readTree(toss.body),
        )
        assertEquals("application/json", calls[2].headers["Content-type"])
        assertEquals(jsonMapper.readTree("""{"status": "DONE"}"""), jsonMapper.readTree(calls[2].body))
        assertTrue(listOf(calls[0], calls[2]).none { "Authorization" in it.headers })

        assertEquals(
            mapOf("status" to "DONE", "pg_payment_key" to PAYMENT_KEY, "failure_code" to null, "approved_at" to APPROVED_AT_UTC),
            jdbcTemplate.queryForMap(
                """
                SELECT status, pg_payment_key, failure_code, CAST(approved_at AS CHAR) AS approved_at
                FROM payment WHERE id = ?
                """,
                paymentId,
            ),
        )
        assertEquals(
            mapOf(
                "type" to "APPROVAL",
                "pg_provider" to "TOSS",
                "pg_transaction_key" to pgOrderId,
                "transacted_at" to APPROVED_AT_UTC,
            ),
            jdbcTemplate.queryForMap(
                """
                SELECT type, pg_provider, pg_transaction_key, CAST(transacted_at AS CHAR) AS transacted_at
                FROM ledger_transaction WHERE payment_id = ?
                """,
                paymentId,
            ),
        )
        assertEquals(
            setOf("TOSS_RECEIVABLE DEBIT 41000", "ADVANCE_RECEIVED CREDIT 41000"),
            jdbcTemplate.queryForList(
                """
                SELECT CONCAT_WS(' ', d.account, d.direction, d.amount)
                FROM ledger_detail d JOIN ledger_transaction t ON t.id = d.ledger_transaction_id
                WHERE t.payment_id = ?
                """,
                String::class.java,
                paymentId,
            ).toSet(),
        )
        assertEquals(2, count("ledger_detail"))
    }

    @Test
    fun `원장 저장이 실패하면 결제는 CONFIRMING으로 남고 주문에 결과를 전달하지 않는다`() {
        val other = UUID.randomUUID().toString()
        addPayment(other, orderId = 11)
        jdbcTemplate.update(
            """
            INSERT INTO ledger_transaction (payment_id, type, pg_provider, pg_transaction_key, transacted_at)
            VALUES (?, 'APPROVAL', 'TOSS', ?, '2027-01-01 00:00:00')
            """,
            paymentId(other),
            pgOrderId,
        )

        assertThrows(ServletException::class.java) { confirm() }

        assertPayment("CONFIRMING", null)
        assertEquals(1, count("ledger_transaction"))
        assertEquals(0, count("ledger_detail"))
        assertEquals(0, resultCalls())
    }

    @ParameterizedTest
    @CsvSource("DONE", "FAILED", "CONFIRMING", "NEEDS_REVIEW")
    fun `같은 요청이 다시 오면 저장된 상태만 반환한다`(status: String) {
        val failureCode = if (status == "FAILED") "REJECT_CARD_PAYMENT" else null
        jdbcTemplate.update(
            "UPDATE payment SET status = ?, pg_payment_key = ?, failure_code = ?, approved_at = ?",
            status, PAYMENT_KEY, failureCode, if (status == "DONE") "2027-01-01 03:00:00" else null,
        )

        expectConfirmed(status, failureCode)

        assertTrue(calls.isEmpty())
    }

    @Test
    fun `같은 요청을 동시에 보내도 토스 호출과 원장 거래는 한 건이다`() {
        val barrier = CyclicBarrier(8)
        val responses = (1..8).map {
            submit {
                barrier.await(WAIT_SECONDS, TimeUnit.SECONDS)
                statusOf(confirm())
            }
        }

        assertEquals(List(8) { 200 }, responses.map { it.get(WAIT_SECONDS, TimeUnit.SECONDS) })
        assertEquals(1, tossCalls())
        assertEquals(1, resultCalls())
        assertEquals(1, count("ledger_transaction"))
        assertEquals(2, count("ledger_detail"))
        assertPayment("DONE", null)
    }

    @Test
    fun `같은 주문의 두 결제를 동시에 승인하면 하나만 진행한다`() {
        val other = UUID.randomUUID().toString()
        addPayment(other)
        respondToss = { reply(it, 200, approvalOf(it)) }
        val barrier = CyclicBarrier(2)

        val responses = listOf(pgOrderId to PAYMENT_KEY, other to "other-key").map { (id, key) ->
            submit {
                barrier.await(WAIT_SECONDS, TimeUnit.SECONDS)
                val response = confirm(id, paymentKey = key).andReturn().response
                response.status to response.contentAsString.contains("PAYMENT_IN_PROGRESS")
            }
        }.map { it.get(WAIT_SECONDS, TimeUnit.SECONDS) }

        assertEquals(setOf(200 to false, 409 to true), responses.toSet())
        assertEquals(1, tossCalls())
        assertEquals(
            listOf("DONE", "READY"),
            jdbcTemplate.queryForList("SELECT status FROM payment ORDER BY status", String::class.java),
        )
    }

    @Test
    fun `먼저 승인하던 결제가 실패하면 같은 주문의 다른 결제를 승인할 수 있다`() {
        val other = UUID.randomUUID().toString()
        addPayment(other)
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        respondToss = {
            entered.countDown()
            release.await(WAIT_SECONDS, TimeUnit.SECONDS)
            reply(it, 400, """{"code": "REJECT_CARD_PAYMENT", "message": "한도초과"}""")
        }
        val first = submit { statusOf(confirm()) }
        assertTrue(entered.await(WAIT_SECONDS, TimeUnit.SECONDS))

        try {
            expectError(409, "PAYMENT_IN_PROGRESS", confirm(other, paymentKey = "other-key"))
        } finally {
            release.countDown()
        }

        assertEquals(200, first.get(WAIT_SECONDS, TimeUnit.SECONDS))
        assertPayment("FAILED", "REJECT_CARD_PAYMENT")
        respondToss = { reply(it, 200, approval(other, paymentKey = "other-key")) }
        confirm(other, paymentKey = "other-key").andExpect {
            status { isOk() }
            jsonPath("$.data.status") { value("DONE") }
        }
    }

    @Test
    fun `다른 회원이나 없는 결제, 다른 금액이면 결제를 바꾸지 않는다`() {
        expectError(404, "PAYMENT_NOT_FOUND", confirm(memberId = 8))
        expectError(404, "PAYMENT_NOT_FOUND", confirm(UUID.randomUUID().toString()))
        expectError(400, "PAYMENT_AMOUNT_MISMATCH", confirm(amount = 40999))

        assertPayment("READY", null)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `저장된 결제 키와 다르면 409를 반환한다`() {
        jdbcTemplate.update("UPDATE payment SET status = 'CONFIRMING', pg_payment_key = 'saved-key'")

        expectError(409, "PAYMENT_KEY_CONFLICT", confirm())

        assertEquals("saved-key", jdbcTemplate.queryForObject("SELECT pg_payment_key FROM payment", String::class.java))
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `다른 결제가 사용한 결제 키이면 409를 반환한다`() {
        val other = UUID.randomUUID().toString()
        addPayment(other, orderId = 11)
        jdbcTemplate.update(
            "UPDATE payment SET status = 'FAILED', pg_payment_key = ? WHERE pg_order_id = ?",
            PAYMENT_KEY, other,
        )

        expectError(409, "PAYMENT_KEY_CONFLICT", confirm())

        assertPayment("READY", null)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `유일 조건과 무관한 DB 오류는 409로 바꾸지 않는다`() {
        val e = assertThrows(RuntimeException::class.java) {
            paymentRepository.updateToConfirming(UUID.fromString(pgOrderId), "a".repeat(256))
        }

        assertFalse(e is BaseException)
        assertTrue(e is DataIntegrityViolationException)
    }

    @ParameterizedTest
    @CsvSource(
        "409, PAYMENT_START_REJECTED, FAILED",
        "404, ORDER_NOT_FOUND, FAILED",
        "409, PAYMENT_START_RETRY, CONFIRMING",
        "404, PAYMENT_START_REJECTED, CONFIRMING",
        "404, UNKNOWN, CONFIRMING",
        "400, INVALID_INPUT, CONFIRMING",
        "500, PAYMENT_START_REJECTED, CONFIRMING",
    )
    fun `주문이 승인 시작을 거절하면 토스를 호출하지 않는다`(httpStatus: Int, code: String, status: String) {
        respondStart = { reply(it, httpStatus, """{"code": "$code", "message": "m", "status": $httpStatus}""") }

        expectConfirmed(status, code.takeIf { status == "FAILED" })

        assertEquals(1, calls.size)
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "200 | {\"data\": {\"status\": \"PENDING_PAYMENT\"}}",
            "200 | {\"data\": {\"status\": \"PAID\"}}",
            "200 | {\"data\": {\"status\": \"UNKNOWN\"}}",
            "200 | {\"data\": {}}",
            "200 | {}",
            "200 | not-json",
            "200 | ''",
            "202 | {\"data\": {\"status\": \"CONFIRMING\"}}",
            "307 | ''",
            "409 | not-json",
            "409 | ''",
            "503 | ''",
            "-1 | ''",
        ],
    )
    fun `주문의 승인 시작을 확인하지 못하면 CONFIRMING을 유지하고 토스를 호출하지 않는다`(httpStatus: Int, body: String) {
        respondStart = { reply(it, httpStatus, body) }

        expectConfirmed("CONFIRMING", null)

        assertEquals(1, calls.size)
    }

    @Test
    fun `승인 시작을 확인하는 동안 결제 상태가 바뀌면 토스를 호출하지 않는다`() {
        respondStart = {
            jdbcTemplate.update("UPDATE payment SET status = 'FAILED', failure_code = 'CHANGED'")
            reply(it, 200, STARTED)
        }

        expectConfirmed("FAILED", "CHANGED")

        assertEquals(1, calls.size)
    }

    @Test
    fun `토스가 승인하는 동안 결제 상태가 바뀌면 저장된 상태를 따른다`() {
        respondToss = {
            jdbcTemplate.update("UPDATE payment SET status = 'FAILED', failure_code = 'CHANGED'")
            reply(it, 200, approval(pgOrderId))
        }

        expectConfirmed("FAILED", "CHANGED")

        assertEquals(0, count("ledger_transaction"))
        assertEquals(jsonMapper.readTree("""{"status": "FAILED"}"""), jsonMapper.readTree(calls.last().body))
    }

    @ParameterizedTest
    @MethodSource("rejectionCodes")
    fun `토스가 확정 거절하면 FAILED를 저장하고 주문에 전달한다`(code: String) {
        respondToss = { reply(it, 400, """{"code": "$code", "message": "거절"}""") }

        expectConfirmed("FAILED", code)

        assertEquals(0, count("ledger_transaction"))
        assertEquals(1, resultCalls())
        assertEquals(jsonMapper.readTree("""{"status": "FAILED"}"""), jsonMapper.readTree(calls.last().body))
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "400 | {\"code\": \"ALREADY_PROCESSED_PAYMENT\"}",
            "409 | {\"code\": \"IDEMPOTENT_REQUEST_PROCESSING\"}",
            "400 | {\"code\": \"PROVIDER_ERROR\"}",
            "401 | {\"code\": \"UNAUTHORIZED_KEY\"}",
            "400 | {\"code\": \"NEW_CODE\"}",
            "400 | {}",
            "400 | not-json",
            "400 | ''",
            "500 | {\"code\": \"REJECT_CARD_PAYMENT\"}",
            "500 | ''",
            "307 | ''",
            "200 | ''",
            "200 | {}",
            "200 | not-json",
            "-1 | ''",
        ],
    )
    fun `토스의 승인 결과를 모르면 CONFIRMING을 유지하고 주문에 전달하지 않는다`(
        httpStatus: Int,
        body: String,
        output: CapturedOutput,
    ) {
        respondToss = { reply(it, httpStatus, body) }

        expectUnknown(output)
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "\"DONE\" | \"IN_PROGRESS\"",
            "\"KRW\" | \"USD\"",
            "\"$PAYMENT_KEY\" | \"other-key\"",
            "\"orderId\": \" | \"orderId\": \"x",
            "41000 | 40999",
            "41000 | 41000.9",
            "\"$APPROVED_AT\" | null",
            "\"$APPROVED_AT\" | \"not-date\"",
            "\"lastTransactionKey\" | \"missing\"",
        ],
    )
    fun `토스 승인 응답이 저장한 결제와 다르면 CONFIRMING을 유지한다`(
        from: String,
        to: String,
        output: CapturedOutput,
    ) {
        val body = approval(pgOrderId).replace(from, to)
        assertFalse(body == approval(pgOrderId))
        respondToss = { reply(it, 200, body) }

        expectUnknown(output)
    }

    @Test
    fun `토스 응답이 제한 시간을 넘으면 CONFIRMING을 유지하고 다시 요청하지 않는다`(output: CapturedOutput) {
        val release = CountDownLatch(1)
        respondToss = { release.await(WAIT_SECONDS, TimeUnit.SECONDS) }

        try {
            expectUnknown(output)
        } finally {
            release.countDown()
        }
    }

    @Test
    fun `토스 응답은 주문의 제한 시간 3초보다 오래 기다린다`() {
        respondToss = {
            Thread.sleep(3500)
            reply(it, 200, approval(pgOrderId))
        }

        expectConfirmed("DONE", null)
    }

    @Test
    fun `토스 연결 10개가 모두 사용 중이어도 주문을 호출할 수 있다`() {
        val pgOrderIds = (1L..10L).map { index ->
            UUID.randomUUID().toString().also { addPayment(it, orderId = 100 + index) }
        }
        val entered = CountDownLatch(10)
        val release = CountDownLatch(1)
        respondToss = {
            entered.countDown()
            release.await(WAIT_SECONDS, TimeUnit.SECONDS)
            reply(it, 200, approvalOf(it))
        }
        val confirms = pgOrderIds.map { submit { statusOf(confirm(it, paymentKey = it)) } }

        try {
            assertTrue(entered.await(WAIT_SECONDS, TimeUnit.SECONDS))
            expectConfirmed("CONFIRMING", null)
            assertEquals(10, tossCalls())
            assertEquals(11, calls.count { it.target.endsWith("/start") })
        } finally {
            release.countDown()
        }
        assertEquals(List(10) { 200 }, confirms.map { it.get(WAIT_SECONDS, TimeUnit.SECONDS) })
        assertEquals(10, count("payment WHERE status = 'DONE'"))
    }

    @ParameterizedTest
    @CsvSource(
        "DONE, 500, ''",
        "DONE, 307, ''",
        "DONE, -1, ''",
        "DONE, 409, PAYMENT_RESULT_CONFLICT",
        "FAILED, 404, ORDER_NOT_FOUND",
        "FAILED, 500, ''",
    )
    fun `결과 전달이 실패해도 저장한 결제와 응답을 유지한다`(
        status: String,
        httpStatus: Int,
        code: String,
        output: CapturedOutput,
    ) {
        val failureCode = "REJECT_CARD_PAYMENT".takeIf { status == "FAILED" }
        if (failureCode != null) respondToss = { reply(it, 400, """{"code": "$failureCode"}""") }
        respondResult = { reply(it, httpStatus, """{"code": "$code"}""") }

        expectConfirmed(status, failureCode)

        assertEquals(1, resultCalls())
        assertTrue(output.out.contains("주문 ID: 10, 결제 ID: ${paymentId(pgOrderId)}, 결제 상태: $status"))
        assertNoSecrets(output)
    }

    private fun addPayment(pgOrderId: String, orderId: Long = 10) {
        jdbcTemplate.update(
            """
            INSERT INTO payment (order_id, member_id, pg_provider, pg_order_id, amount, status)
            VALUES (?, 7, 'TOSS', ?, 41000, 'READY')
            """,
            orderId,
            pgOrderId,
        )
    }

    private fun confirm(
        pgOrderId: String = this.pgOrderId,
        memberId: Long = 7,
        paymentKey: String = PAYMENT_KEY,
        amount: Long = 41000,
    ): ResultActionsDsl = mockMvc.post("/payments/$pgOrderId/confirm") {
        header("X-Member-Id", memberId)
        contentType = MediaType.APPLICATION_JSON
        content = """{"paymentKey": "$paymentKey", "amount": $amount}"""
    }

    private fun expectConfirmed(status: String, failureCode: String?) {
        confirm().andExpect {
            status { isOk() }
            jsonPath("$.data.orderId") { value(10) }
            jsonPath("$.data.status") { value(status) }
            jsonPath("$.data.failureCode") { value(failureCode) }
        }
        assertPayment(status, failureCode)
    }

    private fun expectUnknown(output: CapturedOutput) {
        expectConfirmed("CONFIRMING", null)
        assertEquals(1, tossCalls())
        assertEquals(0, resultCalls())
        assertEquals(0, count("ledger_transaction"))
        assertTrue(output.out.contains("토스 승인 결과를 확인하지 못했습니다"))
        assertNoSecrets(output)
    }

    private fun expectError(status: Int, code: String, result: ResultActionsDsl) {
        result.andExpect {
            status { isEqualTo(status) }
            jsonPath("$.code") { value(code) }
            jsonPath("$.status") { value(status) }
        }
    }

    private fun assertPayment(status: String, failureCode: String?) {
        val payment = jdbcTemplate.queryForMap("SELECT * FROM payment WHERE pg_order_id = ?", pgOrderId)
        assertEquals(status, payment["status"])
        assertEquals(failureCode, payment["failure_code"])
        if (status != "DONE") assertNull(payment["approved_at"])
    }

    private fun assertNoSecrets(output: CapturedOutput) =
        listOf(PAYMENT_KEY, SECRET_KEY, ENCODED_SECRET_KEY).forEach { assertFalse(output.all.contains(it)) }

    private fun paymentId(pgOrderId: String): Long =
        jdbcTemplate.queryForObject("SELECT id FROM payment WHERE pg_order_id = ?", Long::class.java, pgOrderId)!!

    private fun count(table: String): Int =
        jdbcTemplate.queryForObject("SELECT COUNT(*) FROM $table", Int::class.java)!!

    private fun tossCalls(): Int = calls.count { it.target == "POST /v1/payments/confirm" }

    private fun resultCalls(): Int = calls.count { it.target.endsWith("/result") }

    private fun statusOf(result: ResultActionsDsl): Int = result.andReturn().response.status

    private fun <T> submit(task: () -> T): Future<T> = executor.submit(Callable { task() })

    private data class Call(val target: String, val headers: Map<String, String>, val body: String)

    companion object {
        private const val PAYMENT_KEY = "tgen_20270101120000abcd1"
        private const val APPROVED_AT = "2027-01-01T12:00:00+09:00"
        private const val APPROVED_AT_UTC = "2027-01-01 03:00:00.000000"
        private const val STARTED = """{"code": "200.1", "message": "ok", "data": {"status": "CONFIRMING"}}"""
        private const val OK = """{"code": "200.1", "message": "ok"}"""
        private const val WAIT_SECONDS = 20L
        private val ENCODED_SECRET_KEY = Base64.getEncoder().encodeToString("$SECRET_KEY:".toByteArray())

        private val jsonMapper = JsonMapper()
        private val calls = CopyOnWriteArrayList<Call>()

        @Volatile
        private var respondStart: (HttpExchange) -> Unit = {}

        @Volatile
        private var respondToss: (HttpExchange) -> Unit = {}

        @Volatile
        private var respondResult: (HttpExchange) -> Unit = {}

        private val executor = Executors.newCachedThreadPool()

        private val orderServer = startServer {
            if (it.requestURI.path.endsWith("/start")) respondStart(it) else respondResult(it)
        }

        private val tossServer = startServer { respondToss(it) }

        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("payment")

        @JvmStatic
        @DynamicPropertySource
        fun registerUrls(registry: DynamicPropertyRegistry) {
            registry.add("order.url") { "http://localhost:${orderServer.address.port}" }
            registry.add("toss.url") { "http://localhost:${tossServer.address.port}" }
        }

        @JvmStatic
        @AfterAll
        fun stopServers() {
            orderServer.stop(0)
            tossServer.stop(0)
            executor.shutdownNow()
        }

        @JvmStatic
        fun rejectionCodes() = listOf(
            "REJECT_CARD_COMPANY",
            "REJECT_CARD_PAYMENT",
            "REJECT_ACCOUNT_PAYMENT",
            "REJECT_TOSSPAY_INVALID_ACCOUNT",
            "INVALID_REJECT_CARD",
            "FDS_ERROR",
            "INVALID_CARD_EXPIRATION",
            "INVALID_STOPPED_CARD",
            "INVALID_CARD_LOST_OR_STOLEN",
            "INVALID_CARD_NUMBER",
            "INVALID_ACCOUNT_INFO_RE_REGISTER",
            "RESTRICTED_TRANSFER_ACCOUNT",
            "INVALID_PASSWORD",
            "EXCEED_MAX_DAILY_PAYMENT_COUNT",
            "EXCEED_MAX_PAYMENT_AMOUNT",
            "EXCEED_MAX_AMOUNT",
            "EXCEED_MAX_MONTHLY_PAYMENT_AMOUNT",
            "EXCEED_MAX_ONE_DAY_AMOUNT",
            "EXCEED_MAX_ONE_DAY_WITHDRAW_AMOUNT",
            "EXCEED_MAX_ONE_TIME_WITHDRAW_AMOUNT",
            "EXCEED_MAX_AUTH_COUNT",
            "BELOW_MINIMUM_AMOUNT",
            "EXCEED_MAX_CARD_INSTALLMENT_PLAN",
            "INVALID_CARD_INSTALLMENT_PLAN",
            "NOT_SUPPORTED_INSTALLMENT_PLAN_CARD_OR_MERCHANT",
            "NOT_SUPPORTED_MONTHLY_INSTALLMENT_PLAN",
            "NOT_ALLOWED_POINT_USE",
            "NOT_AVAILABLE_PAYMENT",
            "NOT_AVAILABLE_BANK",
            "NOT_FOUND_PAYMENT_SESSION",
            "NOT_FOUND_PAYMENT",
        )

        private fun startServer(respond: (HttpExchange) -> Unit): HttpServer =
            HttpServer.create(InetSocketAddress("localhost", 0), 0).also {
                it.executor = executor
                it.createContext("/") { exchange ->
                    val body = exchange.requestBody.readAllBytes().decodeToString()
                    calls += Call(
                        "${exchange.requestMethod} ${exchange.requestURI.path}",
                        exchange.requestHeaders.mapValues { (_, values) -> values.first() },
                        body,
                    )
                    try {
                        respond(exchange)
                    } finally {
                        exchange.close()
                    }
                }
                it.start()
            }

        private fun approvalOf(exchange: HttpExchange): String {
            val pgOrderId = exchange.requestHeaders.getFirst("Idempotency-Key")
            val request = jsonMapper.readTree(calls.single { it.headers["Idempotency-key"] == pgOrderId }.body)
            return approval(request["orderId"].asString(), request["paymentKey"].asString())
        }

        private fun approval(pgOrderId: String, paymentKey: String = PAYMENT_KEY) = """
            {"mId": "tosspayments", "version": "2022-11-16", "paymentKey": "$paymentKey", "orderId": "$pgOrderId",
             "status": "DONE", "currency": "KRW", "totalAmount": 41000, "approvedAt": "$APPROVED_AT",
             "lastTransactionKey": "$pgOrderId", "method": "카드"}
        """

        private fun reply(exchange: HttpExchange, status: Int, body: String) {
            if (status == -1) return
            val bytes = body.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            if (status == 307) exchange.responseHeaders.add("Location", exchange.requestURI.toString())
            exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            if (bytes.isNotEmpty()) exchange.responseBody.write(bytes)
        }
    }
}

private const val SECRET_KEY = "test_sk_secret"
