package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductOptionGroupInput
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "product_option_values")
class ProductOptionValueEntity(
    val name: String,
    val imageUrl: String?,
    val colorCode: String?,
    val sortOrder: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    fun toDomain(): Product.OptionValue = Product.OptionValue(checkNotNull(id), name, imageUrl, colorCode)

    companion object {
        fun of(value: ProductOptionGroupInput.Value, sortOrder: Int): ProductOptionValueEntity =
            ProductOptionValueEntity(value.name, value.imageUrl, value.colorCode, sortOrder)
    }
}
