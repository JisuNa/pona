package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.ProductAdminSummary
import com.pona.product.domain.model.ProductStatus

data class ProductAdminSummaryResponse(
    val id: Long,
    val categoryId: Long,
    val name: String,
    val status: ProductStatus,
    val price: Long?,
    val stock: Long,
) {
    companion object {
        fun from(product: ProductAdminSummary): ProductAdminSummaryResponse = ProductAdminSummaryResponse(
            product.id,
            product.categoryId,
            product.name,
            product.status,
            product.price,
            product.stock,
        )
    }
}
