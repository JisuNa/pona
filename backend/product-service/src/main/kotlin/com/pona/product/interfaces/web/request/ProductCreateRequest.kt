package com.pona.product.interfaces.web.request

import com.pona.product.domain.model.NewProduct
import com.pona.product.domain.model.NewProductSku
import com.pona.product.domain.model.ProductInfo
import com.pona.product.domain.model.ProductOptionGroupInput
import com.pona.product.domain.model.ProductSkuInfo
import com.pona.product.domain.model.ProductSkuStatus
import com.pona.product.domain.model.ProductStatus

data class ProductCreateRequest(
    val categoryId: Long,
    val brandId: Long,
    val name: String,
    val description: String,
    val imageUrl: String?,
    val status: ProductStatus,
    val optionGroups: List<OptionGroup>,
    val skus: List<Sku>,
) {
    fun toDomain(): NewProduct = NewProduct(
        ProductInfo(categoryId, brandId, name, description, imageUrl),
        status,
        optionGroups.map { group ->
            ProductOptionGroupInput(
                null,
                group.name,
                group.values.map { ProductOptionGroupInput.Value(null, it.name, it.imageUrl, it.colorCode) },
            )
        },
        skus.map {
            NewProduct.Sku(NewProductSku(ProductSkuInfo(it.skuCode, it.price), it.stock, it.status), it.optionValues)
        },
    )

    data class OptionGroup(
        val name: String,
        val values: List<OptionValue>,
    )

    data class OptionValue(
        val name: String,
        val imageUrl: String?,
        val colorCode: String?,
    )

    data class Sku(
        val skuCode: String,
        val price: Long,
        val stock: Int,
        val status: ProductSkuStatus,
        val optionValues: List<String>,
    )
}
