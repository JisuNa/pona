package com.pona.product.application

import com.pona.product.domain.exception.requireInput
import com.pona.product.domain.model.OrderSku
import com.pona.product.domain.repository.ProductSkuRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductSkuService(
    private val productSkuRepository: ProductSkuRepository,
) {
    @Transactional(readOnly = true)
    fun getSkus(skuIds: List<Long>): List<OrderSku> {
        requireInput(skuIds.size in 1..SKU_IDS_MAX_SIZE, "SKU ID는 1~${SKU_IDS_MAX_SIZE}개여야 합니다")
        requireInput(skuIds.all { it >= 1 }, "SKU ID는 1 이상이어야 합니다")
        requireInput(skuIds.distinct().size == skuIds.size, "SKU ID가 중복되었습니다")
        return productSkuRepository.getSkus(skuIds)
    }

    companion object {
        private const val SKU_IDS_MAX_SIZE = 100
    }
}
