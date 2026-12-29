package com.pona.inventory

import com.pona.inventory.application.InventoryService
import com.pona.inventory.domain.exception.BaseException
import com.pona.inventory.domain.exception.ErrorCode
import com.pona.inventory.domain.model.InitialInventories
import com.pona.inventory.domain.model.InventoryOrderStatus
import com.pona.inventory.domain.model.OrderItems
import com.pona.inventory.interfaces.web.InventoryController
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post

@WebMvcTest(InventoryController::class)
class InventoryControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @MockitoBean
    private lateinit var inventories: InventoryService

    @Test
    fun `초기 재고를 등록하면 data 없이 200을 반환한다`() {
        request(ADD, body(item(11, "0"), item(25, "1000000000"))).andExpect {
            status { isOk() }
            content { json("""{"code": "200.1", "message": "ok"}""", JsonCompareMode.STRICT) }
        }
        verify(inventories).addInventories(
            InitialInventories(listOf(InitialInventories.Item(11, 0), InitialInventories.Item(25, 1_000_000_000))),
        )
    }

    @ParameterizedTest
    @EnumSource(InventoryOrderStatus::class)
    fun `차감과 복구는 주문 상태를 data로 반환한다`(status: InventoryOrderStatus) {
        given(inventories.decreaseInventory(1001, OrderItems(listOf(OrderItems.Item(11, Int.MAX_VALUE))))).willReturn(status)
        given(inventories.restoreInventory(1001)).willReturn(status)

        listOf(request(DECREASE, body(item(11, "2147483647"))), mockMvc.post(RESTORE)).forEach {
            it.andExpect {
                status { isOk() }
                content {
                    json(
                        """{"code": "200.1", "message": "ok", "data": {"status": "$status"}}""",
                        JsonCompareMode.STRICT,
                    )
                }
            }
        }
    }

    @Test
    fun `차감은 SKU 100종까지 허용하고 등록은 100종을 넘어도 허용한다`() {
        given(inventories.decreaseInventory(1001, OrderItems((1..100L).map { OrderItems.Item(it, 1) })))
            .willReturn(InventoryOrderStatus.DECREASED)

        request(DECREASE, body(*items(100))).andExpect { status { isOk() } }
        request(ADD, body(*items(101))).andExpect { status { isOk() } }
    }

    @ParameterizedTest
    @MethodSource("invalidBodies")
    fun `등록과 차감 본문이 올바르지 않으면 400을 반환한다`(body: String) {
        request(ADD, body).andExpectInvalidInput()
        request(DECREASE, body).andExpectInvalidInput()
    }

    @Test
    fun `등록 수량이 10억을 넘으면 400을 반환한다`() {
        request(ADD, body(item(11, "1000000001"))).andExpectInvalidInput()
    }

    @Test
    fun `차감 수량이 0이거나 SKU가 100종을 넘으면 400을 반환한다`() {
        request(DECREASE, body(item(11, "0"))).andExpectInvalidInput()
        request(DECREASE, body(*items(101))).andExpectInvalidInput()
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1", "abc", "9223372036854775808"])
    fun `주문 ID가 양의 정수가 아니면 400을 반환한다`(orderId: String) {
        request("/internal/orders/$orderId/decrease", body(item(11, "1"))).andExpectInvalidInput()
        mockMvc.post("/internal/orders/$orderId/restore").andExpectInvalidInput()
    }

    @ParameterizedTest
    @CsvSource("INITIAL_QUANTITY_CONFLICT, 409", "INVENTORY_NOT_READY, 503", "INVENTORY_BUSY, 503")
    fun `서비스 에러를 명세의 상태로 반환한다`(errorCode: ErrorCode, status: Int) {
        given(inventories.restoreInventory(1001)).willThrow(BaseException(errorCode))

        mockMvc.post(RESTORE).andExpect {
            status { isEqualTo(status) }
            content {
                json(
                    """{"code": "$errorCode", "message": "${errorCode.message}", "status": $status}""",
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    private fun request(url: String, body: String): ResultActionsDsl = mockMvc.post(url) {
        contentType = MediaType.APPLICATION_JSON
        content = body
    }

    private fun ResultActionsDsl.andExpectInvalidInput() {
        andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.message") { isNotEmpty() }
            jsonPath("$.status") { value(400) }
        }
        verifyNoInteractions(inventories)
    }

    companion object {
        private const val ADD = "/internal/inventories"
        private const val DECREASE = "/internal/orders/1001/decrease"
        private const val RESTORE = "/internal/orders/1001/restore"

        private fun item(skuId: Long, quantity: String) = """{"skuId": $skuId, "quantity": $quantity}"""

        private fun items(count: Int): Array<String> = Array(count) { item(it + 1L, "1") }

        private fun body(vararg items: String) = """{"items": [${items.joinToString()}]}"""

        @JvmStatic
        fun invalidBodies(): List<String> = listOf(
            "",
            "{",
            "{}",
            """{"items": null}""",
            body(),
            body("null"),
            body("""{"skuId": 11}"""),
            body("""{"quantity": 1}"""),
            body("""{"skuId": null, "quantity": 1}"""),
            body(item(11, "null")),
            body(item(0, "1")),
            body(item(-1, "1")),
            body(item(11, "-1")),
            body(item(11, "2147483648")),
            body(item(11, "\"abc\"")),
            body(item(11, "1"), item(11, "2")),
        )
    }
}
