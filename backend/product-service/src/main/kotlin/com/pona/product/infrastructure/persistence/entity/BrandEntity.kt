package com.pona.product.infrastructure.persistence.entity

import com.pona.product.domain.model.Brand
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "brands")
class BrandEntity(
    val name: String,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    fun toDomain(): Brand = Brand(checkNotNull(id), name)
}
