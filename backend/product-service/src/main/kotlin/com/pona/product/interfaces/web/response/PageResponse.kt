package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.PageResult

data class PageResponse<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Long,
) {
    companion object {
        fun <T, R> from(result: PageResult<T>, transform: (T) -> R): PageResponse<R> = PageResponse(
            result.items.map(transform),
            result.query.page,
            result.query.size,
            result.totalElements,
            result.totalPages,
        )
    }
}
