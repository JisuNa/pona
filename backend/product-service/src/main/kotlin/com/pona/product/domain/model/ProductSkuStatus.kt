package com.pona.product.domain.model

enum class ProductSkuStatus(
    override val code: String,
) : CodeEnum {
    ON_SALE("ON_SALE"),
    STOPPED("STOPPED"),
}
