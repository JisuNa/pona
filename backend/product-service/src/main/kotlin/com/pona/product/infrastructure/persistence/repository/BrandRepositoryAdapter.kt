package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.model.Brand
import com.pona.product.domain.repository.BrandRepository
import com.pona.product.infrastructure.persistence.entity.QBrandEntity.Companion.brandEntity
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.stereotype.Repository

@Repository
class BrandRepositoryAdapter(
    private val queryFactory: JPAQueryFactory,
) : BrandRepository {
    override fun findAll(): List<Brand> = queryFactory
        .selectFrom(brandEntity)
        .orderBy(brandEntity.name.asc(), brandEntity.id.asc())
        .fetch()
        .map { it.toDomain() }

    override fun existsById(id: Long): Boolean = queryFactory
        .selectOne()
        .from(brandEntity)
        .where(brandEntity.id.eq(id))
        .fetchFirst() != null
}
