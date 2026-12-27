package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductStatus
import jakarta.persistence.CascadeType
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table

@Entity
@Table(name = "products")
class ProductEntity(
    val categoryId: Long,
    val brandId: Long,
    val name: String,
    val description: String,
    val imageUrl: String?,
    val status: ProductStatus,
    @OneToMany(cascade = [CascadeType.PERSIST])
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    @OrderBy("id")
    val optionGroups: MutableList<ProductOptionGroupEntity> = mutableListOf(),
    @OneToMany(cascade = [CascadeType.PERSIST])
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    @OrderBy("id")
    val skus: MutableList<ProductSkuEntity> = mutableListOf(),
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    fun toDomain(brandName: String): Product = Product(
        checkNotNull(id),
        categoryId,
        brandId,
        brandName,
        name,
        description,
        imageUrl,
        status,
        optionGroups.map { it.toDomain() },
        skus.map { it.toDomain() },
    )
}
