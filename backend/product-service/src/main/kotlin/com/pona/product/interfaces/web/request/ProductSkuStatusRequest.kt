package com.pona.product.interfaces.web.request

import com.pona.product.domain.model.ProductSkuStatus

data class ProductSkuStatusRequest(
    val status: ProductSkuStatus,
)
