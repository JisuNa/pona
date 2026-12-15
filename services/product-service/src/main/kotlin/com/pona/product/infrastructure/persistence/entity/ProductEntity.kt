package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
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
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private val id: Long = 0,
    @Column(name = "category_id", nullable = false)
    private val categoryId: Long,
    @Column(nullable = false)
    private val name: String,
    @Column(nullable = false, columnDefinition = "TEXT")
    private val description: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private val status: ProductStatus,
    @OneToMany
    @JoinColumn(name = "product_id", nullable = false)
    @OrderBy("id ASC")
    private val options: List<ProductOptionEntity> = emptyList(),
) {
    fun toDomain(): Product = Product(id, categoryId, name, description, status, options.map { it.toDomain() })
}
