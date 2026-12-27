package com.pona.product.domain.model

import com.pona.product.domain.exception.requireImageUrl
import com.pona.product.domain.exception.requireInput
import com.pona.product.domain.exception.requireLength

class ProductInfo(
    val categoryId: Long,
    val brandId: Long,
    name: String,
    val description: String,
    val imageUrl: String?,
) {
    val name: String = name.trim()

    init {
        requireLength(this.name, 255, "상품 이름")
        requireInput(
            description.toByteArray().size <= DESCRIPTION_MAX_BYTES,
            "상품 설명은 UTF-8 ${DESCRIPTION_MAX_BYTES}바이트 이하여야 합니다",
        )
        requireImageUrl(imageUrl)
    }

    companion object {
        private const val DESCRIPTION_MAX_BYTES = 65_535
    }
}
