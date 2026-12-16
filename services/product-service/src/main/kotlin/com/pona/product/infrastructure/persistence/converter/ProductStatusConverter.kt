package com.pona.product.infrastructure.persistence.converter

import com.pona.product.domain.model.ProductStatus
import jakarta.persistence.Converter

@Converter(autoApply = true)
class ProductStatusConverter : AbstractCodeEnumConverter<ProductStatus>(ProductStatus::class.java)
