package com.pona.product.domain.model

import com.pona.product.domain.exception.requireInput

class NewProductSku(
    val info: ProductSkuInfo,
    val stock: Int,
    val status: ProductSkuStatus,
) {
    init {
        requireInput(stock >= 0, "재고는 0 이상이어야 합니다")
    }
}
