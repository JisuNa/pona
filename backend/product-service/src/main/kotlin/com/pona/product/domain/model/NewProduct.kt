package com.pona.product.domain.model

import com.pona.product.domain.exception.requireInput

class NewProduct(
    val info: ProductInfo,
    val status: ProductStatus,
    val optionGroups: List<ProductOptionGroupInput>,
    val skus: List<Sku>,
) {
    init {
        requireInput(optionGroups.size <= OPTION_GROUP_MAX_COUNT, "옵션 종류는 ${OPTION_GROUP_MAX_COUNT}개 이하여야 합니다")
        requireInput(skus.isNotEmpty(), "SKU가 1개 이상 있어야 합니다")
        requireInput(optionGroups.isNotEmpty() || skus.size == 1, "옵션이 없는 상품의 SKU는 1개여야 합니다")
        val valueNames = optionGroups.map { group -> group.values.map { it.name }.toSet() }
        requireInput(
            skus.all { sku ->
                sku.optionValues.size == valueNames.size && sku.optionValues.zip(valueNames).all { (name, names) -> name in names }
            },
            "SKU의 옵션값은 옵션 종류 순서대로 등록한 이름을 하나씩 골라야 합니다",
        )
        requireInput(skus.distinctBy { it.optionValues }.size == skus.size, "SKU의 옵션 조합이 겹칩니다")
    }

    class Sku(
        val sku: NewProductSku,
        optionValues: List<String>,
    ) {
        val optionValues: List<String> = optionValues.map { it.trim() }
    }

    companion object {
        private const val OPTION_GROUP_MAX_COUNT = 5
    }
}
