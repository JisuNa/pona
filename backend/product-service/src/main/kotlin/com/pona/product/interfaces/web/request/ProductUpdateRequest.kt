package com.pona.product.interfaces.web.request

import com.pona.product.domain.model.ProductInfo

data class ProductUpdateRequest(
    val categoryId: Long,
    val brandId: Long,
    val name: String,
    val description: String,
) {
    fun toDomain(): ProductInfo = ProductInfo(categoryId, brandId, name, description)
}
