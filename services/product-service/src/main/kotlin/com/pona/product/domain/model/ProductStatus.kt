package com.pona.product.domain.model

enum class ProductStatus(
    override val code: String,
) : CodeEnum {
    ON_SALE("ON_SALE"),
    HIDDEN("HIDDEN"),
}
