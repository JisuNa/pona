package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.ProductOption

data class ProductOptionResponse(
    val id: Long,
    val name: String,
    val price: Long,
) {
    companion object {
        fun from(option: ProductOption): ProductOptionResponse = ProductOptionResponse(option.id, option.name, option.price)
    }
}
