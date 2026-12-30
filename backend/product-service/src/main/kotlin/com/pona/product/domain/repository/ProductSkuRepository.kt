package com.pona.product.domain.repository

import com.pona.product.domain.model.NewProductSku
import com.pona.product.domain.model.OrderSku
import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.PageResult
import com.pona.product.domain.model.ProductSkuInfo
import com.pona.product.domain.model.ProductSkuStatus
import com.pona.product.domain.model.ProductSkuStock

interface ProductSkuRepository {
    fun findStocks(productId: Long?, keyword: String?, query: PageQuery): PageResult<ProductSkuStock>

    fun findStock(id: Long): Int?

    fun getSkus(skuIds: List<Long>): List<OrderSku>

    fun create(productId: Long, sku: NewProductSku, valueIdsByGroupId: Map<Long, Long>): Long

    fun updateInfo(id: Long, info: ProductSkuInfo): Boolean

    fun updateStatus(id: Long, status: ProductSkuStatus): Boolean

    fun adjustStock(id: Long, delta: Int): Boolean
}
