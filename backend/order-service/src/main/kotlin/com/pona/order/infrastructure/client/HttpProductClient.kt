package com.pona.order.infrastructure.client

import com.pona.order.application.port.out.ProductClient
import com.pona.order.domain.exception.BaseException
import com.pona.order.domain.exception.ErrorCode
import com.pona.order.domain.model.OrderableSku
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
class HttpProductClient(
    @Value("\${product.url}") url: String,
) : ProductClient {
    private val client = RestClient.builder()
        .baseUrl(url)
        .requestFactory(
            JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build())
                .apply { setReadTimeout(READ_TIMEOUT) },
        )
        .build()

    override fun getSkus(skuIds: List<Long>): List<OrderableSku> = try {
        client.post().uri(LOOKUP_PATH).body(SkuLookupRequest(skuIds)).retrieve().body<SkuLookupResponse>()?.data?.items
            ?: throw RestClientException("상품 응답 본문이 없습니다")
    } catch (e: RestClientException) {
        log.error("주문할 상품 정보를 조회하지 못했습니다: {}", e.message)
        throw BaseException(ErrorCode.PRODUCT_UNAVAILABLE)
    }

    private companion object {
        const val LOOKUP_PATH = "/internal/skus/lookup"
        val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(1)
        val READ_TIMEOUT: Duration = Duration.ofSeconds(3)
        val log = LoggerFactory.getLogger(HttpProductClient::class.java)
    }
}
