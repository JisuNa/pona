package com.pona.payment

import com.pona.payment.application.PaymentService
import com.pona.payment.infrastructure.config.JacksonConfig
import com.pona.payment.interfaces.web.PaymentController
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@WebMvcTest(PaymentController::class)
@Import(JacksonConfig::class)
class PaymentControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @MockitoBean
    private lateinit var paymentService: PaymentService

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["abc", "0x1", "0", "-1"])
    fun `회원 ID가 없거나 1 이상의 10진수가 아니면 400을 반환한다`(memberId: String?) {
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
            """{"orderId": "10"}""",
            """{"orderId": 1.5}""",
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

    private fun expectInvalidInput(
        memberId: String? = "7",
        body: String = """{"orderId": 10}""",
        type: MediaType = MediaType.APPLICATION_JSON,
    ) {
        mockMvc.post("/payments") {
            memberId?.let { header("X-Member-Id", it) }
            contentType = type
            content = body
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.status") { value(400) }
        }
        verifyNoInteractions(paymentService)
    }
}
