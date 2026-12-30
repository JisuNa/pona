package com.pona.order

import com.pona.order.application.OrderService
import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.ErrorCode
import com.pona.order.domain.model.NewOrder
import com.pona.order.domain.model.OrderDetail
import com.pona.order.domain.model.OrderListItem
import com.pona.order.domain.model.OrderStatus
import com.pona.order.domain.model.OrderSummary
import com.pona.order.domain.model.PageQuery
import com.pona.order.domain.model.PageResult
import com.pona.order.domain.vo.IdempotencyKey
import com.pona.order.domain.vo.SelectedOption
import com.pona.order.domain.vo.ShippingAddress
import com.pona.order.infrastructure.config.JacksonConfig
import com.pona.order.interfaces.web.OrderController
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.Instant
import java.time.LocalDate

@WebMvcTest(OrderController::class)
@Import(JacksonConfig::class)
class OrderControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @MockitoBean
    private lateinit var orderService: OrderService

    @Test
    fun `주문을 생성하면 앞뒤 공백을 없앤 값을 전달하고 주문 요약을 반환한다`() {
        val order = NewOrder(
            listOf(NewOrder.Item(42, 2, 18000)),
            ShippingAddress("홍길동", "010-0000-0000", "04524", "서울특별시 중구 세종대로 110", null),
        )
        given(orderService.addOrder(1, KEY, order)).willReturn(SUMMARY)

        create(body(address = address(name = " 홍길동 ", detail = "\" \""))).andExpect {
            status { isOk() }
            content { json("""{"code": "200.1", "message": "ok", "data": {$SUMMARY_JSON}}""", JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `주문 목록을 기간과 페이지로 조회한다`() {
        val query = PageQuery(1, 2)
        given(orderService.getOrders(1, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), query))
            .willReturn(PageResult(listOf(OrderListItem(SUMMARY, "쿠션", null, 3)), query, 3))

        list("from=2026-12-01&to=2026-12-01&page=1&size=2").andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {"code": "200.1", "message": "ok", "data": {
                      "items": [{$SUMMARY_JSON,
                        "representativeProductName": "쿠션", "representativeProductImageUrl": null, "itemCount": 3}],
                      "page": 1, "size": 2, "totalElements": 3, "totalPages": 2
                    }}
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @Test
    fun `목록 조건을 생략하면 기간 제한 없이 첫 페이지 20개를 조회한다`() {
        val query = PageQuery(0, 20)
        given(orderService.getOrders(1, null, null, query)).willReturn(PageResult(emptyList(), query, 0))

        list("").andExpect {
            status { isOk() }
            jsonPath("$.data.items") { isEmpty() }
            jsonPath("$.data.size") { value(20) }
        }
    }

    @Test
    fun `주문 상세를 조회하면 주문 상품과 배송지를 함께 반환한다`() {
        val item = OrderDetail.Item(
            42, 7, "쿠션", "https://cdn.pona.com/7.png", 3, "포나", listOf(SelectedOption("색상", "01호")), 18000, 2,
        )
        val address = ShippingAddress("홍길동", "010-0000-0000", "04524", "서울특별시 중구 세종대로 110", "1층")
        given(orderService.getOrder(1, 10)).willReturn(OrderDetail(SUMMARY, listOf(item), address))

        detail("10").andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {"code": "200.1", "message": "ok", "data": {$SUMMARY_JSON,
                      "items": [{"skuId": 42, "productId": 7, "productName": "쿠션",
                        "productImageUrl": "https://cdn.pona.com/7.png", "brandId": 3, "brandName": "포나",
                        "selectedOptions": [{"name": "색상", "value": "01호"}], "unitPrice": 18000, "quantity": 2}],
                      "shippingAddress": ${address()}
                    }}
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @ParameterizedTest
    @MethodSource("invalidBodies")
    fun `주문 생성 본문이 올바르지 않으면 400을 반환한다`(body: String) {
        create(body).andExpectInvalidInput()
    }

    @Test
    fun `SKU 100종과 앞뒤 공백을 뺀 길이가 컬럼 길이와 같은 배송지는 허용한다`() {
        val address = address(
            " ${"😀".repeat(50)} ",
            " ${"0".repeat(30)} ",
            " ${"1".repeat(20)} ",
            " ${"가".repeat(255)} ",
            "\" ${"나".repeat(255)} \"",
        )
        val order = NewOrder(
            (1..100L).map { NewOrder.Item(it, 2, 18000) },
            ShippingAddress("😀".repeat(50), "0".repeat(30), "1".repeat(20), "가".repeat(255), "나".repeat(255)),
        )
        given(orderService.addOrder(1, KEY, order)).willReturn(SUMMARY)

        create(body((1..100).joinToString { item(it) }, address)).andExpect { status { isOk() } }
    }

    @ParameterizedTest
    @CsvSource(
        "X-Member-Id,",
        "X-Member-Id, abc",
        "X-Member-Id, 0x1",
        "X-Member-Id, 0",
        "X-Member-Id, -1",
        "Idempotency-Key,",
        "Idempotency-Key, abc",
        "Idempotency-Key, 1-1-1-1-1",
    )
    fun `주문 생성 헤더가 없거나 형식이 틀리면 400을 반환한다`(name: String, value: String?) {
        val headers = mapOf("X-Member-Id" to "1", "Idempotency-Key" to KEY.value.toString()) + (name to value)
        mockMvc.post("/orders") {
            headers.forEach { (key, headerValue) -> headerValue?.let { header(key, it) } }
            contentType = MediaType.APPLICATION_JSON
            content = body()
        }.andExpectInvalidInput()
    }

    @ParameterizedTest
    @ValueSource(strings = ["0x1", "0", "-1"])
    fun `목록과 상세 조회의 회원 ID가 1 이상의 10진수가 아니면 400을 반환한다`(memberId: String) {
        list("", memberId).andExpectInvalidInput()
        detail("10", memberId).andExpectInvalidInput()
    }

    @Test
    fun `JSON이 아닌 Content-Type은 400을 반환한다`() {
        create(body(), MediaType.TEXT_PLAIN).andExpectInvalidInput()
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "from=2026-12-02&to=2026-12-01",
            "from=20261201",
            "from=0999-12-31",
            "to=+10000-01-01",
            "to=2026-02-30",
            "from=2026-12-01Z",
            "from=2026-12-01-07:00",
            "to=2026-12-01Z",
            "to=2026-12-01-07:00",
            "page=-1",
            "size=0",
            "size=101",
            "page=2147483647&size=2",
            "page=0x10",
            "size=0x10",
        ],
    )
    fun `목록 조건이 올바르지 않으면 400을 반환한다`(query: String) {
        list(query).andExpectInvalidInput()
    }

    @ParameterizedTest
    @ValueSource(strings = ["abc", "0x10"])
    fun `주문 식별자가 10진수가 아니면 400을 반환한다`(orderId: String) {
        detail(orderId).andExpectInvalidInput()
    }

    @ParameterizedTest
    @CsvSource(
        "ORDER_NOT_FOUND, 404",
        "IDEMPOTENCY_KEY_CONFLICT, 409",
        "SKU_UNAVAILABLE, 409",
        "PRICE_CHANGED, 409",
        "PRODUCT_UNAVAILABLE, 503",
    )
    fun `서비스 에러를 명세의 상태로 반환한다`(errorCode: ErrorCode, status: Int) {
        given(orderService.getOrder(1, 10)).willThrow(BaseException(errorCode))

        detail("10").andExpect {
            status { isEqualTo(status) }
            jsonPath("$.code") { value(errorCode.name) }
            jsonPath("$.message") { value(errorCode.message) }
            jsonPath("$.status") { value(status) }
        }
    }

    private fun create(body: String, type: MediaType = MediaType.APPLICATION_JSON): ResultActionsDsl = mockMvc.post("/orders") {
        header("X-Member-Id", "1")
        header("Idempotency-Key", KEY.value.toString())
        contentType = type
        content = body
    }

    private fun list(query: String, memberId: String = "1"): ResultActionsDsl =
        mockMvc.get("/orders?$query") { header("X-Member-Id", memberId) }

    private fun detail(orderId: String, memberId: String = "1"): ResultActionsDsl =
        mockMvc.get("/orders/$orderId") { header("X-Member-Id", memberId) }

    private fun ResultActionsDsl.andExpectInvalidInput() {
        andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.status") { value(400) }
        }
        verifyNoInteractions(orderService)
    }

    companion object {
        private val KEY = IdempotencyKey.of("0b9f7c1e-5d0a-4c55-9d2b-3f1a2b3c4d5e")
        private val SUMMARY = OrderSummary(
            10,
            OrderStatus.PENDING_PAYMENT,
            36000,
            Instant.parse("2026-12-24T03:15:00Z"),
            Instant.parse("2026-12-24T03:00:00Z"),
        )
        private const val SUMMARY_JSON = """"id": 10, "status": "PENDING_PAYMENT", "totalAmount": 36000,
            "paymentExpiresAt": "2026-12-24T03:15:00Z", "createdAt": "2026-12-24T03:00:00Z""""

        private fun item(skuId: Int = 42, quantity: String = "2", price: String = "18000") =
            """{"skuId": $skuId, "quantity": $quantity, "expectedUnitPrice": $price}"""

        private fun address(
            name: String = "홍길동",
            phone: String = "010-0000-0000",
            postalCode: String = "04524",
            address: String = "서울특별시 중구 세종대로 110",
            detail: String = "\"1층\"",
        ) = """{"recipientName": "$name", "recipientPhone": "$phone", "postalCode": "$postalCode",
            "address": "$address", "addressDetail": $detail}"""

        private fun body(items: String = item(), address: String = address()) =
            """{"items": [$items], "shippingAddress": $address}"""

        @JvmStatic
        fun invalidBodies(): List<String> = listOf(
            "{",
            """{"items": [${item()}]}""",
            body(items = ""),
            body(items = (1..101).joinToString { item(it) }),
            body(items = "${item()}, ${item()}"),
            body(items = """{"skuId": 42, "expectedUnitPrice": 18000}"""),
            body(items = item(skuId = 0)),
            body(items = item(skuId = -1)),
            body(items = item(quantity = "0")),
            body(items = item(quantity = "1.5")),
            body(items = item(price = "0")),
            body(address = address(name = " ")),
            body(address = address(name = "가".repeat(51))),
            body(address = address(name = "\\uD800")),
            body(address = address(phone = "\\uD800")),
            body(address = address(postalCode = "\\uD800")),
            body(address = address(address = "\\uD800")),
            body(address = address(detail = "\"\\uD800\"")),
            body(address = address(phone = "0".repeat(31))),
            body(address = address(postalCode = "0".repeat(21))),
            body(address = address(address = "가".repeat(256))),
            body(address = address(detail = "\"${"가".repeat(256)}\"")),
        )
    }
}
