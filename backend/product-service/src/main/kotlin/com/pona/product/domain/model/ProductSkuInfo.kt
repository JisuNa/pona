package com.pona.product.domain.model

import com.pona.product.domain.exception.requireInput
import com.pona.product.domain.exception.requireLength

class ProductSkuInfo(
    skuCode: String,
    val price: Long,
) {
    val skuCode: String = skuCode.trim().uppercase()

    init {
        requireLength(this.skuCode, 50, "SKU 코드")
        requireInput(price >= 1, "가격은 1 이상이어야 합니다")
    }
}
