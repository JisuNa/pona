package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.Product
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "product_options")
class ProductOptionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private val id: Long = 0,
    @Column(nullable = false)
    private val name: String,
    @Column(nullable = false)
    private val price: Long,
) {
    fun toDomain(): Product.Option = Product.Option(id, name, price)
}
