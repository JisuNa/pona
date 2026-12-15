package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.Product

data class ProductOptionResponse(
    val id: Long,
    val name: String,
    val price: Long,
) {
    companion object {
        fun from(option: Product.Option): ProductOptionResponse = ProductOptionResponse(option.id, option.name, option.price)
    }
}
