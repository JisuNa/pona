package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.Product

data class ProductOptionGroupsResponse(
    val optionGroups: List<ProductOptionGroupResponse>,
) {
    companion object {
        fun from(groups: List<Product.OptionGroup>): ProductOptionGroupsResponse =
            ProductOptionGroupsResponse(groups.map { ProductOptionGroupResponse.from(it) })
    }
}
