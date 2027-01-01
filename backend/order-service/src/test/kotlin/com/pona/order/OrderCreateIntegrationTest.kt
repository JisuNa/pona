package com.pona.order

import com.pona.order.application.port.out.InventoryClient
import com.pona.order.application.port.out.InventoryResult
import com.pona.order.application.port.out.ProductClient
import com.pona.order.domain.model.NewOrder
import com.pona.order.domain.model.Order
import com.pona.order.domain.model.OrderableSku
import com.pona.order.domain.model.StockItem
import com.pona.order.domain.repository.OrderRepository
import com.pona.order.domain.vo.IdempotencyKey
import com.pona.order.domain.vo.SelectedOption
import com.pona.order.domain.vo.ShippingAddress
import com.pona.order.interfaces.scheduler.OrderStockScheduler
import jakarta.persistence.EntityManagerFactory
import org.hibernate.SessionFactory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.ArgumentMatchers.anyList
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.BDDMockito.given
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest(properties = ["spring.jpa.hibernate.ddl-auto=validate"])
@AutoConfigureMockMvc
@Testcontainers
@MockitoBean(types = [OrderStockScheduler::class])
class OrderCreateIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbcTemplate: JdbcTemplate,
    @Autowired private val orderRepository: OrderRepository,
    @Autowired private val entityManagerFactory: EntityManagerFactory,
) {
    @MockitoBean
    private lateinit var productClient: ProductClient

    @MockitoBean
    private lateinit var inventoryClient: InventoryClient

    @BeforeEach
    fun setUp() {
        listOf("order_shipping_address", "order_item", "`order`").forEach { jdbcTemplate.update("DELETE FROM $it") }
        given(productClient.getSkus(listOf(42, 7))).willReturn(listOf(sku(7, 5000), sku(42, 18000)))
        given(inventoryClient.decreaseStock(anyOrderId(), anyItems())).willReturn(InventoryResult.DECREASED)
    }

    @Test
    fun `주문을 저장하고 재고를 차감하면 결제 대기 상태로 반환한다`() {
        create().andExpect {
            status { isOk() }
            jsonPath("$.data.status") { value("PENDING_PAYMENT") }
            jsonPath("$.data.totalAmount") { value(41000) }
        }

        val order = jdbcTemplate.queryForMap(
            """
            SELECT member_id, idempotency_key, total_amount, status,
                   TIMESTAMPDIFF(MICROSECOND, created_at, payment_expires_at) AS timeout,
                   ABS(TIMESTAMPDIFF(SECOND, created_at, UTC_TIMESTAMP(6))) < 60 AS stored_in_utc
            FROM `order`
            """,
        )
        assertEquals(KEY, order["idempotency_key"])
        assertEquals("PENDING_PAYMENT", order["status"])
        assertEquals(900_000_000L, order["timeout"])
        assertEquals(1L, (order["stored_in_utc"] as Number).toLong())
        val item = jdbcTemplate.queryForMap("SELECT * FROM order_item WHERE sku_id = 42")
        assertEquals("SKU-42", item["sku_code"])
        assertEquals("상품 42", item["product_name"])
        assertEquals(
            "01호",
            jdbcTemplate.queryForObject(
                "SELECT selected_options ->> '$[0].value' FROM order_item WHERE sku_id = 42",
                String::class.java,
            ),
        )
        assertEquals("홍길동", jdbcTemplate.queryForMap("SELECT * FROM order_shipping_address")["recipient_name"])
    }

    @Test
    fun `주문 상품은 여러 개여도 INSERT 한 번으로 저장한다`() {
        val before = insertCount()

        create().andExpect { status { isOk() } }

        assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_item", Int::class.java))
        assertEquals(3, insertCount() - before)
    }

    @Test
    fun `주문을 저장할 때 조회 없이 주문, 상품, 배송지 INSERT만 실행한다`() {
        val order = Order.of(
            1,
            IdempotencyKey.of(KEY),
            NewOrder(
                listOf(NewOrder.Item(42, 2, 18000), NewOrder.Item(7, 1, 5000)),
                ShippingAddress("홍길동", "010-0000-0000", "04524", "서울특별시 중구 세종대로 110", null),
            ),
            listOf(sku(42, 18000), sku(7, 5000)),
            Instant.now(),
        )
        val statistics = entityManagerFactory.unwrap(SessionFactory::class.java).statistics
        statistics.isStatisticsEnabled = true
        try {
            statistics.clear()
            orderRepository.save(order)
            assertEquals(3, statistics.prepareStatementCount)
        } finally {
            statistics.isStatisticsEnabled = false
        }
    }

    @Test
    fun `같은 키와 같은 내용이면 상품 순서가 달라도 기존 주문을 반환한다`() {
        val first = create().andReturn().response.contentAsString
        val second = create(body(items = listOf(item(7, 1, 5000), item(42, 2, 18000)))).andReturn().response.contentAsString

        assertEquals(first, second)
        assertEquals(1, orderCount())
        verify(productClient, times(1)).getSkus(listOf(42, 7))
        verify(inventoryClient, times(1)).decreaseStock(anyOrderId(), anyItems())
        verifyNoMoreInteractions(productClient, inventoryClient)
    }

    @ParameterizedTest
    @CsvSource("PENDING_PAYMENT, EXPIRED", "RESTORE_PENDING, EXPIRED", "CONFIRMING, CONFIRMING")
    fun `기한이 지난 기존 주문은 만료로 표시한다`(stored: String, expected: String) {
        create()
        jdbcTemplate.update("UPDATE `order` SET status = ?, payment_expires_at = '2026-01-01 00:00:00'", stored)

        create().andExpect { jsonPath("$.data.status") { value(expected) } }
    }

    @Test
    fun `같은 키로 상품이나 배송지가 다르면 409를 반환한다`() {
        create()

        create(body(items = listOf(item(42, 3, 18000), item(7, 1, 5000)))).andExpectError(409, "IDEMPOTENCY_KEY_CONFLICT")
        create(body(recipientName = "김철수")).andExpectError(409, "IDEMPOTENCY_KEY_CONFLICT")
        assertEquals(1, orderCount())
    }

    @Test
    fun `다른 회원은 같은 키로 주문할 수 있다`() {
        create(memberId = 1).andExpect { status { isOk() } }
        create(memberId = 2).andExpect { status { isOk() } }

        assertEquals(2, orderCount())
    }

    @Test
    fun `같은 키로 동시에 요청해도 주문과 재고 차감은 한 번만 처리한다`() {
        val barrier = CyclicBarrier(2)
        given(productClient.getSkus(listOf(42, 7))).willAnswer {
            barrier.await(10, TimeUnit.SECONDS)
            listOf(sku(42, 18000), sku(7, 5000))
        }

        val statuses = Executors.newFixedThreadPool(2).use { executor ->
            List(2) { CompletableFuture.supplyAsync({ create().andReturn().response.status }, executor) }.map { it.join() }
        }

        assertEquals(listOf(200, 200), statuses)
        assertEquals(1, orderCount())
        verify(inventoryClient, times(1)).decreaseStock(anyOrderId(), anyItems())
    }

    @Test
    fun `판매하지 않거나 없는 SKU가 있으면 주문을 만들지 않는다`() {
        given(productClient.getSkus(listOf(42, 7))).willReturn(listOf(sku(42, 18000), sku(7, 5000).copy(onSale = false)))
        create().andExpectError(409, "SKU_UNAVAILABLE")

        given(productClient.getSkus(listOf(42, 7))).willReturn(listOf(sku(42, 18000)))
        create().andExpectError(409, "SKU_UNAVAILABLE")

        assertNotOrdered()
    }

    @Test
    fun `판매가가 기대한 가격과 다르면 주문을 만들지 않는다`() {
        given(productClient.getSkus(listOf(42, 7))).willReturn(listOf(sku(42, 20000), sku(7, 5000)))

        create().andExpectError(409, "PRICE_CHANGED")
        assertNotOrdered()
    }

    @Test
    fun `주문 금액이 표현 범위를 넘으면 주문을 만들지 않는다`() {
        val price = 5_000_000_000_000_000_000
        given(productClient.getSkus(listOf(42, 7))).willReturn(listOf(sku(42, price), sku(7, price)))

        create(body(items = listOf(item(42, 1, price), item(7, 1, price)))).andExpectError(400, "INVALID_INPUT")
        assertNotOrdered()
    }

    private fun assertNotOrdered() {
        assertEquals(0, orderCount())
        verify(inventoryClient, never()).decreaseStock(anyOrderId(), anyItems())
    }

    private fun insertCount(): Long =
        (jdbcTemplate.queryForMap("SHOW GLOBAL STATUS LIKE 'Com_insert'")["Value"] as String).toLong()

    private fun orderCount(): Int? = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM `order`", Int::class.java)

    private fun create(body: String = body(), memberId: Long = 1): ResultActionsDsl = mockMvc.post("/orders") {
        header("X-Member-Id", memberId)
        header("Idempotency-Key", KEY)
        contentType = MediaType.APPLICATION_JSON
        content = body
    }

    private fun ResultActionsDsl.andExpectError(status: Int, code: String) = andExpect {
        status { isEqualTo(status) }
        jsonPath("$.code") { value(code) }
    }

    companion object {
        private const val KEY = "0b9f7c1e-5d0a-4c55-9d2b-3f1a2b3c4d5e"

        @Container
        @ServiceConnection
        @JvmStatic
        val mysql = MySQLContainer("mysql:8.4.13").withDatabaseName("order")

        private fun anyOrderId(): Long = anyLong()

        private fun anyItems(): List<StockItem> = anyList()

        private fun sku(id: Long, price: Long) = OrderableSku(
            id, true, "SKU-$id", 3, "상품 $id", null, 1, "포나", listOf(SelectedOption("색상", "01호")), price,
        )

        private fun item(skuId: Long, quantity: Int, price: Long) =
            """{"skuId": $skuId, "quantity": $quantity, "expectedUnitPrice": $price}"""

        private fun body(
            items: List<String> = listOf(item(42, 2, 18000), item(7, 1, 5000)),
            recipientName: String = "홍길동",
        ) = """
            {"items": $items, "shippingAddress": {
              "recipientName": "$recipientName", "recipientPhone": "010-0000-0000",
              "postalCode": "04524", "address": "서울특별시 중구 세종대로 110", "addressDetail": null
            }}
        """
    }
}
