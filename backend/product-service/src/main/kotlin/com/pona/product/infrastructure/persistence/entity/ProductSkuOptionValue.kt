package com.pona.product.infrastructure.persistence.entity

import jakarta.persistence.Embeddable

@Embeddable
data class ProductSkuOptionValue(
    val optionGroupId: Long,
    val optionValueId: Long,
)
