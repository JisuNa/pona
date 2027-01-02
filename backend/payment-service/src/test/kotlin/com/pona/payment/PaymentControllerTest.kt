package com.pona.payment

import com.pona.payment.application.PaymentConfirmService
import com.pona.payment.application.PaymentService
import com.pona.payment.interfaces.web.PaymentController
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@WebMvcTest(PaymentController::class)
class PaymentControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @MockitoBean
    private lateinit var paymentService: PaymentService

    @MockitoBean
    private lateinit var paymentConfirmService: PaymentConfirmService

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["abc", "0", "-1"])
    fun `회원 ID가 없거나 1 이상의 정수가 아니면 400을 반환한다`(memberId: String?) {
        expectInvalidInput(memberId = memberId)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "",
            "{",
            "10",
            "{}",
            """{"orderId": null}""",
            """{"orderId": 0}""",
            """{"orderId": -1}""",
        ],
    )
    fun `본문이 올바르지 않으면 400을 반환한다`(body: String) {
        expectInvalidInput(body = body)
    }

    @Test
    fun `JSON이 아닌 Content-Type은 400을 반환한다`() {
        expectInvalidInput(type = MediaType.TEXT_PLAIN)
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["abc", "0", "-1"])
    fun `승인 요청의 회원 ID가 없거나 1 이상의 정수가 아니면 400을 반환한다`(memberId: String?) {
        expectInvalidInput(memberId = memberId, path = CONFIRM_PATH, body = CONFIRM_BODY)
    }

    @ParameterizedTest
    @MethodSource("invalidConfirmBodies")
    fun `승인 요청의 본문이 올바르지 않으면 400을 반환한다`(body: String) {
        expectInvalidInput(path = CONFIRM_PATH, body = body)
    }

    @Test
    fun `승인 요청의 금액이 1보다 작으면 어떤 값이 잘못됐는지 알려 준다`() {
        mockMvc.post(CONFIRM_PATH) {
            header("X-Member-Id", "7")
            contentType = MediaType.APPLICATION_JSON
            content = """{"paymentKey": "key", "amount": 0}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.message") { value("amount 값은 1 이상이어야 합니다") }
        }
    }

    @Test
    fun `승인 요청의 토스 주문번호가 UUID가 아니면 400을 반환한다`() {
        expectInvalidInput(path = "/payments/abc/confirm", body = CONFIRM_BODY)
    }

    @Test
    fun `승인 요청의 Content-Type이 JSON이 아니면 400을 반환한다`() {
        expectInvalidInput(path = CONFIRM_PATH, body = CONFIRM_BODY, type = MediaType.TEXT_PLAIN)
    }

    private fun expectInvalidInput(
        memberId: String? = "7",
        body: String = """{"orderId": 10}""",
        type: MediaType = MediaType.APPLICATION_JSON,
        path: String = "/payments",
    ) {
        mockMvc.post(path) {
            memberId?.let { header("X-Member-Id", it) }
            contentType = type
            content = body
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.status") { value(400) }
        }
        verifyNoInteractions(paymentService, paymentConfirmService)
    }

    companion object {
        private const val CONFIRM_PATH = "/payments/3f0c7a52-9d0e-4b7a-8c15-2e6f4a90b1d3/confirm"
        private const val CONFIRM_BODY = """{"paymentKey": "key", "amount": 1}"""

        @JvmStatic
        fun invalidConfirmBodies() = listOf(
            "",
            "{",
            "{}",
            """{"amount": 1}""",
            """{"paymentKey": null, "amount": 1}""",
            """{"paymentKey": "", "amount": 1}""",
            """{"paymentKey": " ", "amount": 1}""",
            """{"paymentKey": "${"a".repeat(201)}", "amount": 1}""",
            """{"paymentKey": "key"}""",
            """{"paymentKey": "key", "amount": null}""",
            """{"paymentKey": "key", "amount": 0}""",
            """{"paymentKey": "key", "amount": -1}""",
            """{"paymentKey": "key", "amount": 1.9}""",
        )
    }
}
