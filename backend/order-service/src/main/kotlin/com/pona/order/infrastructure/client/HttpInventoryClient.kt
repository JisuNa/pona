package com.pona.order.infrastructure.client

import com.pona.order.application.port.out.InventoryClient
import com.pona.order.application.port.out.InventoryResult
import com.pona.order.domain.model.StockItem
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.body
import java.net.http.HttpClient
import java.time.Duration

@Component
class HttpInventoryClient(
    @Value("\${inventory.url}") url: String,
) : InventoryClient {
    private val client = RestClient.builder()
        .baseUrl(url)
        .requestFactory(
            JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build())
                .apply { setReadTimeout(READ_TIMEOUT) },
        )
        .build()

    override fun decreaseStock(orderId: Long, items: List<StockItem>): InventoryResult =
        getResult(orderId, client.post().uri(DECREASE_PATH, orderId).body(InventoryDecreaseRequest(items)))

    override fun restoreStock(orderId: Long): InventoryResult =
        getResult(orderId, client.post().uri(RESTORE_PATH, orderId))

    private fun getResult(orderId: Long, request: RestClient.RequestHeadersSpec<*>): InventoryResult = try {
        request.retrieve().body<InventoryOrderResponse>()?.data?.status
            ?: throw RestClientException("재고 응답 본문이 없습니다")
    } catch (e: RestClientException) {
        log.error("주문 {}의 재고 처리 결과를 확인하지 못했습니다: {}", orderId, e.message)
        InventoryResult.UNKNOWN
    }

    private companion object {
        const val DECREASE_PATH = "/internal/orders/{orderId}/decrease"
        const val RESTORE_PATH = "/internal/orders/{orderId}/restore"
        val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(1)
        val READ_TIMEOUT: Duration = Duration.ofSeconds(3)
        val log = LoggerFactory.getLogger(HttpInventoryClient::class.java)
    }
}
