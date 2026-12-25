package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.NewProductSku
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductSkuStatus
import jakarta.persistence.CollectionTable
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OrderBy
import jakarta.persistence.Table

@Entity
@Table(name = "product_skus")
class ProductSkuEntity(
    val skuCode: String,
    val price: Long,
    val status: ProductSkuStatus,
    val stock: Int,
    val optionKey: String,
    @ElementCollection
    @CollectionTable(name = "product_sku_option_values", joinColumns = [JoinColumn(name = "sku_id")])
    @OrderBy("optionGroupId")
    val optionValues: List<ProductSkuOptionValue> = emptyList(),
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    fun toDomain(): Product.Sku =
        Product.Sku(checkNotNull(id), skuCode, price, status, stock, optionValues.map { it.optionValueId })

    companion object {
        fun of(sku: NewProductSku, valueIdsByGroupId: Map<Long, Long>): ProductSkuEntity = ProductSkuEntity(
            sku.info.skuCode,
            sku.info.price,
            sku.status,
            sku.stock,
            valueIdsByGroupId.values.sorted().joinToString("-"),
            valueIdsByGroupId.map { (groupId, valueId) -> ProductSkuOptionValue(groupId, valueId) },
        )
    }
}
