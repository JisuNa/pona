package com.pona.product.domain.model

import com.pona.product.domain.exception.requireInput
import com.pona.product.domain.exception.requireLength

class CategoryInput(
    val parentId: Long?,
    name: String,
    val sortOrder: Int,
) {
    val name: String = name.trim()

    init {
        requireLength(this.name, 50, "카테고리 이름")
        requireInput(sortOrder >= 0, "표시 순서는 0 이상이어야 합니다")
    }
}
