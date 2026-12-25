package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.Product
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
@Table(name = "product_option_groups")
class ProductOptionGroupEntity(
    val name: String,
    @OneToMany(cascade = [CascadeType.PERSIST])
    @JoinColumn(name = "option_group_id", nullable = false, updatable = false)
    @OrderBy("sortOrder, id")
    val values: MutableList<ProductOptionValueEntity> = mutableListOf(),
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    fun toDomain(): Product.OptionGroup = Product.OptionGroup(checkNotNull(id), name, values.map { it.toDomain() })
}
