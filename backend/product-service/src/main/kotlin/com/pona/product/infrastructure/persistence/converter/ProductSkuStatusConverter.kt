package com.pona.product.infrastructure.persistence.converter

import com.pona.product.domain.model.ProductSkuStatus
import jakarta.persistence.Converter

@Converter(autoApply = true)
class ProductSkuStatusConverter : AbstractCodeEnumConverter<ProductSkuStatus>(ProductSkuStatus::class.java)
