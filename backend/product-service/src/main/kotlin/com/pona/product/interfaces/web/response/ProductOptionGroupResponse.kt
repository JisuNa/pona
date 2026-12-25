package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.Product

data class ProductOptionGroupResponse(
    val id: Long,
    val name: String,
    val values: List<Value>,
) {
    data class Value(
        val id: Long,
        val name: String,
        val imageUrl: String?,
        val colorCode: String?,
    )

    companion object {
        fun from(group: Product.OptionGroup): ProductOptionGroupResponse = ProductOptionGroupResponse(
            group.id,
            group.name,
            group.values.map { Value(it.id, it.name, it.imageUrl, it.colorCode) },
        )
    }
}
