package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.Category
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "categories")
class CategoryEntity(
    val parentId: Long?,
    val name: String,
    val sortOrder: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    fun toDomain(): Category = Category(checkNotNull(id), parentId, name, sortOrder)
}
