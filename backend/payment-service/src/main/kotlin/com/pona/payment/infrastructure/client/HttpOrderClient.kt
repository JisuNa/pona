package com.pona.payment.infrastructure.client

import com.pona.payment.application.port.out.OrderClient
import com.pona.payment.domain.exception.BaseException
import com.pona.payment.domain.exception.ErrorCode
import com.pona.payment.domain.model.Order
import com.pona.payment.domain.model.OrderStatus
import com.pona.payment.domain.model.PaymentStartResult
import com.pona.payment.domain.model.PaymentStatus
import com.pona.payment.domain.vo.MemberId
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body
import org.springframework.web.client.toEntity

@Component
class HttpOrderClient(
    restClientBuilder: RestClient.Builder,
    @Value("\${order.url}") url: String,
) : OrderClient {
    private val restClient = restClientBuilder.baseUrl(url).build()

    override fun getOrder(memberId: MemberId, orderId: Long): Order = try {
        val order = restClient.get().uri(ORDER_PATH, orderId).header(MEMBER_ID_HEADER, memberId.value.toString())
            .retrieve().body<OrderResponse>()?.data
            ?: throw RestClientException("주문 응답 본문이 없습니다")
        if (order.id != orderId) throw RestClientException("요청과 다른 주문 ${order.id}이 응답되었습니다")
        order
    } catch (_: HttpClientErrorException.NotFound) {
        throw BaseException(ErrorCode.ORDER_NOT_FOUND)
    } catch (e: RestClientException) {
        log.error("주문 {}의 정보를 조회하지 못했습니다: {}", orderId, e.message)
        throw BaseException(ErrorCode.ORDER_UNAVAILABLE)
    }

    override fun startPayment(orderId: Long, paymentId: Long): PaymentStartResult = try {
        val response = restClient.post().uri(START_PATH, orderId, paymentId)
            .retrieve().toEntity<OrderStartResponse>()
        val orderStatus = response.body?.data?.status
        if (response.statusCode == HttpStatus.OK && orderStatus == OrderStatus.CONFIRMING) {
            PaymentStartResult.Started
        } else {
            logStartFailure(orderId, paymentId, "${response.statusCode}, 주문 상태 $orderStatus")
            PaymentStartResult.Unknown
        }
    } catch (e: RestClientResponseException) {
        val code = e.errorCode()
        if (code != null && START_REJECTIONS[code] == e.statusCode) {
            PaymentStartResult.Rejected(code)
        } else {
            logStartFailure(orderId, paymentId, "${e.statusCode}, $code")
            PaymentStartResult.Unknown
        }
    } catch (e: RestClientException) {
        logStartFailure(orderId, paymentId, e.message)
        PaymentStartResult.Unknown
    }

    override fun applyPaymentResult(orderId: Long, paymentId: Long, status: PaymentStatus) {
        try {
            val response = restClient.post().uri(RESULT_PATH, orderId, paymentId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(OrderResultRequest(status))
                .retrieve().toBodilessEntity()
            if (response.statusCode != HttpStatus.OK) {
                logResultFailure(orderId, paymentId, status, response.statusCode.toString())
            }
        } catch (e: RestClientResponseException) {
            logResultFailure(orderId, paymentId, status, "${e.statusCode}, ${e.errorCode()}")
        } catch (e: RestClientException) {
            logResultFailure(orderId, paymentId, status, e.message)
        }
    }

    private fun logStartFailure(orderId: Long, paymentId: Long, reason: String?) =
        log.error("주문의 승인 시작을 확인하지 못했습니다. 주문 ID: {}, 결제 ID: {}, 원인: {}", orderId, paymentId, reason)

    private fun logResultFailure(orderId: Long, paymentId: Long, status: PaymentStatus, reason: String?) = log.error(
        "주문에 결제 결과를 전달하지 못했습니다. 주문 ID: {}, 결제 ID: {}, 결제 상태: {}, 원인: {}",
        orderId, paymentId, status, reason,
    )

    private companion object {
        const val ORDER_PATH = "/orders/{orderId}"
        const val START_PATH = "/internal/orders/{orderId}/payments/{paymentId}/start"
        const val RESULT_PATH = "/internal/orders/{orderId}/payments/{paymentId}/result"
        const val MEMBER_ID_HEADER = "X-Member-Id"
        val START_REJECTIONS = mapOf(
            "PAYMENT_START_REJECTED" to HttpStatus.CONFLICT,
            "ORDER_NOT_FOUND" to HttpStatus.NOT_FOUND,
        )
        val log = LoggerFactory.getLogger(HttpOrderClient::class.java)
    }
}
