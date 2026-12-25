package com.pona.product.interfaces.web.request

import com.pona.product.domain.model.ProductStatus

data class ProductStatusRequest(
    val status: ProductStatus,
)
