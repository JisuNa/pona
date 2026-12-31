package com.pona.product.application

import com.pona.product.application.port.out.InventoryClient
import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.domain.exception.requireInput
import com.pona.product.domain.model.InitialInventory
import com.pona.product.domain.model.NewProductSku
import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.PageResult
import com.pona.product.domain.model.ProductSkuInfo
import com.pona.product.domain.model.ProductSkuStatus
import com.pona.product.domain.model.ProductSkuStock
import com.pona.product.domain.repository.ProductRepository
import com.pona.product.domain.repository.ProductSkuRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductSkuAdminService(
    private val productSkuRepository: ProductSkuRepository,
    private val productRepository: ProductRepository,
    private val inventoryClient: InventoryClient,
) {
    @Transactional(readOnly = true)
    fun getSkuStocks(productId: Long?, keyword: String?, page: Int, size: Int): PageResult<ProductSkuStock> =
        productSkuRepository.findStocks(productId, keyword?.trim()?.ifEmpty { null }, PageQuery(page, size))

    @Transactional
    fun addSku(productId: Long, sku: NewProductSku, optionValueIds: List<Long>): Long {
        val product = productRepository.findById(productId) ?: throw BaseException(ErrorCode.PRODUCT_NOT_FOUND)
        val valueIdsByGroupId = product.optionGroups
            .flatMap { group -> group.values.filter { it.id in optionValueIds }.map { group.id to it.id } }
            .toMap()
        requireInput(
            optionValueIds.size == product.optionGroups.size && valueIdsByGroupId.size == product.optionGroups.size,
            "상품의 옵션 종류마다 옵션값을 하나씩 골라야 합니다",
        )
        val id = productSkuRepository.create(productId, sku, valueIdsByGroupId)
        inventoryClient.addInventories(listOf(InitialInventory(id, sku.stock)))
        return id
    }

    @Transactional
    fun updateSku(id: Long, info: ProductSkuInfo) {
        if (!productSkuRepository.updateInfo(id, info)) throw BaseException(ErrorCode.SKU_NOT_FOUND)
    }

    @Transactional
    fun updateSkuStatus(id: Long, status: ProductSkuStatus) {
        if (!productSkuRepository.updateStatus(id, status)) throw BaseException(ErrorCode.SKU_NOT_FOUND)
    }

    @Transactional
    fun adjustStock(id: Long, delta: Int): Int {
        requireInput(delta != 0, "재고 증감량은 0이 아니어야 합니다")
        val adjusted = productSkuRepository.adjustStock(id, delta)
        val stock = productSkuRepository.findStock(id) ?: throw BaseException(ErrorCode.SKU_NOT_FOUND)
        if (!adjusted) {
            throw BaseException(if (delta < 0) ErrorCode.INSUFFICIENT_STOCK else ErrorCode.STOCK_LIMIT_EXCEEDED)
        }
        return stock
    }
}
