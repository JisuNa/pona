package com.pona.product.domain.model

import com.pona.product.domain.exception.requireInput

class NewProductSku(
    val info: ProductSkuInfo,
    val stock: Int,
    val status: ProductSkuStatus,
) {
    init {
        requireInput(stock in 0..MAX_STOCK, "재고는 0~${MAX_STOCK}이어야 합니다")
    }

    companion object {
        private const val MAX_STOCK = 1_000_000_000
    }
}
