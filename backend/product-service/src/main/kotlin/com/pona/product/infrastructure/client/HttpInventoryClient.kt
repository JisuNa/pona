package com.pona.product.infrastructure.client

import com.pona.product.application.port.out.InventoryClient
import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.domain.model.InitialInventory
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException

@Component
class HttpInventoryClient(
    restClientBuilder: RestClient.Builder,
    @Value("\${inventory.url}") url: String,
) : InventoryClient {
    private val restClient = restClientBuilder.baseUrl(url).build()

    override fun addInventories(items: List<InitialInventory>) {
        try {
            restClient.post().uri(ADD_PATH).body(InventoryAddRequest(items)).retrieve().toBodilessEntity()
        } catch (e: RestClientException) {
            log.error("SKU {}의 초기 재고를 등록하지 못했습니다: {}", items.map { it.skuId }, e.message)
            throw BaseException(ErrorCode.INVENTORY_UNAVAILABLE)
        }
    }

    private companion object {
        const val ADD_PATH = "/internal/inventories"
        val log = LoggerFactory.getLogger(HttpInventoryClient::class.java)
    }
}
