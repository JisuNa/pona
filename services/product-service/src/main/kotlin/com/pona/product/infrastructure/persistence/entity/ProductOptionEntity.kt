package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.Product
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "product_options")
class ProductOptionEntity(
    val name: String,
    val price: Long,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    fun toDomain(): Product.Option = Product.Option(checkNotNull(id), name, price)
}
