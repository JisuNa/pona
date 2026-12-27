package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductSkuStatus
import com.pona.product.domain.model.ProductStatus

data class ProductAdminDetailResponse(
    val id: Long,
    val categoryId: Long,
    val brandId: Long,
    val name: String,
    val description: String,
    val imageUrl: String?,
    val status: ProductStatus,
    val optionGroups: List<ProductOptionGroupResponse>,
    val skus: List<Sku>,
) {
    data class Sku(
        val id: Long,
        val skuCode: String,
        val price: Long,
        val status: ProductSkuStatus,
        val stock: Int,
        val optionValueIds: List<Long>,
    )

    companion object {
        fun from(product: Product): ProductAdminDetailResponse = ProductAdminDetailResponse(
            product.id,
            product.categoryId,
            product.brandId,
            product.name,
            product.description,
            product.imageUrl,
            product.status,
            product.optionGroups.map { ProductOptionGroupResponse.from(it) },
            product.skus.map { Sku(it.id, it.skuCode, it.price, it.status, it.stock, it.optionValueIds) },
        )
    }
}
