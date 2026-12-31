package com.pona.product.application

import com.pona.product.domain.model.OrderSku
import com.pona.product.domain.repository.ProductSkuRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductSkuService(
    private val productSkuRepository: ProductSkuRepository,
) {
    @Transactional(readOnly = true)
    fun getSkus(skuIds: List<Long>): List<OrderSku> = productSkuRepository.getSkus(skuIds)
}
