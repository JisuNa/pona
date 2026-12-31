package com.pona.product.infrastructure.client

import com.pona.product.application.port.out.InventoryClient
import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.domain.model.InitialInventory
import org.apache.hc.client5.http.config.ConnectionConfig
import org.apache.hc.client5.http.impl.classic.HttpClients
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder
import org.apache.hc.core5.util.Timeout
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import java.time.Duration

@Component
class HttpInventoryClient(
    @Value("\${inventory.url}") url: String,
) : InventoryClient {
    private val client = RestClient.builder()
        .baseUrl(url)
        .requestFactory(
            HttpComponentsClientHttpRequestFactory(
                HttpClients.custom()
                    .setConnectionManager(
                        PoolingHttpClientConnectionManagerBuilder.create()
                            .setMaxConnPerRoute(MAX_CONNECTIONS)
                            .setMaxConnTotal(MAX_CONNECTIONS)
                            .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(Timeout.of(CONNECT_TIMEOUT)).build())
                            .build(),
                    )
                    .disableAutomaticRetries()
                    .build(),
            ).apply {
                setConnectionRequestTimeout(CONNECT_TIMEOUT)
                setReadTimeout(READ_TIMEOUT)
            },
        )
        .build()

    override fun addInventories(items: List<InitialInventory>) {
        try {
            client.post().uri(ADD_PATH).body(InventoryAddRequest(items)).retrieve().toBodilessEntity()
        } catch (e: RestClientException) {
            log.error("SKU {}의 초기 재고를 등록하지 못했습니다: {}", items.map { it.skuId }, e.message)
            throw BaseException(ErrorCode.INVENTORY_UNAVAILABLE)
        }
    }

    private companion object {
        const val ADD_PATH = "/internal/inventories"
        const val MAX_CONNECTIONS = 10
        val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(1)
        val READ_TIMEOUT: Duration = Duration.ofSeconds(3)
        val log = LoggerFactory.getLogger(HttpInventoryClient::class.java)
    }
}
