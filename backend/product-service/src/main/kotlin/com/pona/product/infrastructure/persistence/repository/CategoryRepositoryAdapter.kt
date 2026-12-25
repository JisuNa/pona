package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.domain.model.CategoryInput
import com.pona.product.domain.model.CategoryTree
import com.pona.product.domain.repository.CategoryRepository
import com.pona.product.infrastructure.persistence.entity.CategoryEntity
import com.pona.product.infrastructure.persistence.entity.QCategoryEntity.Companion.categoryEntity
import com.querydsl.jpa.impl.JPAQueryFactory
import jakarta.persistence.EntityManager
import org.hibernate.exception.ConstraintViolationException
import org.springframework.stereotype.Repository

@Repository
class CategoryRepositoryAdapter(
    private val queryFactory: JPAQueryFactory,
    private val entityManager: EntityManager,
) : CategoryRepository {
    override fun findTree(): CategoryTree =
        CategoryTree(queryFactory.selectFrom(categoryEntity).fetch().map { it.toDomain() })

    override fun create(input: CategoryInput): Long = translateConstraintViolation {
        val category = CategoryEntity(input.parentId, input.name, input.sortOrder)
        entityManager.persist(category)
        checkNotNull(category.id)
    }

    override fun update(id: Long, input: CategoryInput) {
        translateConstraintViolation {
            queryFactory.update(categoryEntity)
                .set(categoryEntity.parentId, input.parentId)
                .set(categoryEntity.name, input.name)
                .set(categoryEntity.sortOrder, input.sortOrder)
                .where(categoryEntity.id.eq(id))
                .execute()
        }
    }

    override fun delete(id: Long): Boolean = try {
        queryFactory.delete(categoryEntity).where(categoryEntity.id.eq(id)).execute() == 1L
    } catch (_: ConstraintViolationException) {
        throw BaseException(ErrorCode.CATEGORY_IN_USE)
    }
}
