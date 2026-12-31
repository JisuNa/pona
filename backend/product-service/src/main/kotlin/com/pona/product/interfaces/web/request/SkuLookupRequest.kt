package com.pona.product.interfaces.web.request

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size
import org.hibernate.validator.constraints.UniqueElements

data class SkuLookupRequest(
    @field:Size(min = 1, max = 100, message = "SKU ID는 {min}~{max}개여야 합니다")
    @field:UniqueElements(message = "SKU ID가 중복되었습니다")
    val skuIds: List<@Min(1, message = "SKU ID는 {value} 이상이어야 합니다") Long>,
)
