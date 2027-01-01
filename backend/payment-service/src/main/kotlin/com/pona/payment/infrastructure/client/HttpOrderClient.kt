package com.pona.payment.infrastructure.client

import com.pona.payment.application.port.out.OrderClient
import com.pona.payment.domain.exception.BaseException
import com.pona.payment.domain.exception.ErrorCode
import com.pona.payment.domain.model.Order
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.body

@Component
class HttpOrderClient(
    restClientBuilder: RestClient.Builder,
    @Value("\${order.url}") url: String,
) : OrderClient {
    private val restClient = restClientBuilder.baseUrl(url).build()

    override fun getOrder(memberId: Long, orderId: Long): Order = try {
        val order = restClient.get().uri(ORDER_PATH, orderId).header(MEMBER_ID_HEADER, memberId.toString())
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

    private companion object {
        const val ORDER_PATH = "/orders/{orderId}"
        const val MEMBER_ID_HEADER = "X-Member-Id"
        val log = LoggerFactory.getLogger(HttpOrderClient::class.java)
    }
}
