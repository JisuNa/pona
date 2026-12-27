package com.pona.product.domain.model

data class Product(
    val id: Long,
    val categoryId: Long,
    val brandId: Long,
    val brandName: String,
    val name: String,
    val description: String,
    val imageUrl: String?,
    val status: ProductStatus,
    val optionGroups: List<OptionGroup>,
    val skus: List<Sku>,
) {
    fun onSaleOnly(): Product? {
        val onSaleSkus = skus.filter { it.status == ProductSkuStatus.ON_SALE }
        if (status != ProductStatus.ON_SALE || onSaleSkus.isEmpty()) return null
        val usedValueIds = onSaleSkus.flatMap { it.optionValueIds }.toSet()
        return copy(
            optionGroups = optionGroups.map { group -> group.copy(values = group.values.filter { it.id in usedValueIds }) },
            skus = onSaleSkus,
        )
    }

    data class OptionGroup(
        val id: Long,
        val name: String,
        val values: List<OptionValue>,
    )

    data class OptionValue(
        val id: Long,
        val name: String,
        val imageUrl: String?,
        val colorCode: String?,
    )

    data class Sku(
        val id: Long,
        val skuCode: String,
        val price: Long,
        val status: ProductSkuStatus,
        val stock: Int,
        val optionValueIds: List<Long>,
    ) {
        val soldOut: Boolean get() = stock == 0
    }
}
