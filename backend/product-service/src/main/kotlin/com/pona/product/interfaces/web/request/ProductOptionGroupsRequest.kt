package com.pona.product.interfaces.web.request

import com.pona.product.domain.model.ProductOptionGroupInput

data class ProductOptionGroupsRequest(
    val optionGroups: List<OptionGroup>,
) {
    fun toDomain(): List<ProductOptionGroupInput> = optionGroups.map { group ->
        ProductOptionGroupInput(
            group.id,
            group.name,
            group.values.map { ProductOptionGroupInput.Value(it.id, it.name, it.imageUrl, it.colorCode) },
        )
    }

    data class OptionGroup(
        val id: Long,
        val name: String,
        val values: List<OptionValue>,
    )

    data class OptionValue(
        val id: Long?,
        val name: String,
        val imageUrl: String?,
        val colorCode: String?,
    )
}
