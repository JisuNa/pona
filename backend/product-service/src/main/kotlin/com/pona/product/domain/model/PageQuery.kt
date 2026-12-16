package com.pona.product.domain.model

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode

class PageQuery(
    val page: Int,
    val size: Int,
) {
    init {
        if (page < 0 || size !in MIN_SIZE..MAX_SIZE || page.toLong() * size > Int.MAX_VALUE) {
            throw BaseException(
                ErrorCode.INVALID_INPUT,
                "page는 0 이상, size는 ${MIN_SIZE}~${MAX_SIZE}이며 조회 위치는 ${Int.MAX_VALUE} 이하여야 합니다",
            )
        }
    }

    companion object {
        private const val MIN_SIZE = 1
        private const val MAX_SIZE = 100
    }
}
