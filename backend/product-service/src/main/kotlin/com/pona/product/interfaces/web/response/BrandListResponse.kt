package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.Brand

data class BrandListResponse(
    val items: List<Item>,
) {
    data class Item(
        val id: Long,
        val name: String,
    )

    companion object {
        fun from(brands: List<Brand>): BrandListResponse = BrandListResponse(brands.map { Item(it.id, it.name) })
    }
}
