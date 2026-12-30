package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.model.NewProductSku
import com.pona.product.domain.model.OrderSku
import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.PageResult
import com.pona.product.domain.model.ProductSkuInfo
import com.pona.product.domain.model.ProductSkuStatus
import com.pona.product.domain.model.ProductSkuStock
import com.pona.product.domain.repository.ProductSkuRepository
import com.pona.product.domain.vo.SelectedOption
import com.pona.product.infrastructure.persistence.entity.ProductEntity
import com.pona.product.infrastructure.persistence.entity.ProductSkuEntity
import com.pona.product.infrastructure.persistence.entity.QBrandEntity.Companion.brandEntity
import com.pona.product.infrastructure.persistence.entity.QProductEntity.Companion.productEntity
import com.pona.product.infrastructure.persistence.entity.QProductOptionGroupEntity.Companion.productOptionGroupEntity
import com.pona.product.infrastructure.persistence.entity.QProductOptionValueEntity.Companion.productOptionValueEntity
import com.pona.product.infrastructure.persistence.entity.QProductSkuEntity.Companion.productSkuEntity
import com.pona.product.infrastructure.persistence.entity.QProductSkuOptionValue.Companion.productSkuOptionValue
import com.querydsl.jpa.impl.JPAQueryFactory
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
class ProductSkuRepositoryAdapter(
    private val queryFactory: JPAQueryFactory,
    private val entityManager: EntityManager,
) : ProductSkuRepository {
    override fun findStocks(productId: Long?, keyword: String?, query: PageQuery): PageResult<ProductSkuStock> {
        val conditions = arrayOf(
            productId?.let { productEntity.id.eq(it) },
            keyword?.let { productEntity.name.contains(it).or(productSkuEntity.skuCode.contains(it)) },
        )
        val rows = queryFactory
            .select(productSkuEntity, productEntity.id, productEntity.name)
            .from(productEntity)
            .join(productEntity.skus, productSkuEntity)
            .where(*conditions)
            .orderBy(productSkuEntity.id.desc())
            .offset(query.page.toLong() * query.size)
            .limit(query.size.toLong())
            .fetch()
        val total = queryFactory.select(productSkuEntity.count())
            .from(productEntity)
            .join(productEntity.skus, productSkuEntity)
            .where(*conditions)
            .fetchOne() ?: 0
        val skus = rows.map { checkNotNull(it.get(productSkuEntity)).toDomain() }
        val valueNames = findOptionValueNames(skus.flatMap { it.optionValueIds }.toSet())
        val items = rows.zip(skus) { row, sku ->
            ProductSkuStock(
                sku.id,
                sku.skuCode,
                checkNotNull(row.get(productEntity.id)),
                checkNotNull(row.get(productEntity.name)),
                sku.optionValueIds.joinToString(" / ") { valueNames.getValue(it) }.ifEmpty { null },
                sku.status,
                sku.stock,
            )
        }
        return PageResult(items, query, total)
    }

    override fun findStock(id: Long): Int? = queryFactory
        .select(productSkuEntity.stock)
        .from(productSkuEntity)
        .where(productSkuEntity.id.eq(id))
        .fetchOne()

    override fun getSkus(skuIds: List<Long>): List<OrderSku> = queryFactory
        .select(
            productSkuEntity.id,
            productSkuEntity.skuCode,
            productSkuEntity.price,
            productSkuEntity.status,
            productEntity.id,
            productEntity.name,
            productEntity.imageUrl,
            productEntity.status,
            brandEntity.id,
            brandEntity.name,
            productOptionGroupEntity.name,
            productOptionValueEntity.name,
        )
        .from(productEntity)
        .join(productEntity.skus, productSkuEntity)
        .join(brandEntity).on(brandEntity.id.eq(productEntity.brandId))
        .leftJoin(productSkuEntity.optionValues, productSkuOptionValue)
        .leftJoin(productOptionGroupEntity).on(productOptionGroupEntity.id.eq(productSkuOptionValue.optionGroupId))
        .leftJoin(productOptionValueEntity).on(productOptionValueEntity.id.eq(productSkuOptionValue.optionValueId))
        .where(productSkuEntity.id.`in`(skuIds))
        .orderBy(productOptionGroupEntity.id.asc())
        .fetch()
        .groupBy { checkNotNull(it.get(productSkuEntity.id)) }
        .map { (skuId, rows) ->
            val row = rows.first()
            OrderSku(
                skuId,
                checkNotNull(row.get(productSkuEntity.skuCode)),
                checkNotNull(row.get(productSkuEntity.price)),
                checkNotNull(row.get(productSkuEntity.status)),
                checkNotNull(row.get(productEntity.id)),
                checkNotNull(row.get(productEntity.name)),
                row.get(productEntity.imageUrl),
                checkNotNull(row.get(productEntity.status)),
                checkNotNull(row.get(brandEntity.id)),
                checkNotNull(row.get(brandEntity.name)),
                rows.mapNotNull { option ->
                    option.get(productOptionGroupEntity.name)
                        ?.let { SelectedOption(it, checkNotNull(option.get(productOptionValueEntity.name))) }
                },
            )
        }

    override fun create(productId: Long, sku: NewProductSku, valueIdsByGroupId: Map<Long, Long>): Long =
        translateConstraintViolation {
            val entity = ProductSkuEntity.of(sku, valueIdsByGroupId)
            entityManager.find(ProductEntity::class.java, productId).skus.add(entity)
            entityManager.flush()
            checkNotNull(entity.id)
        }

    override fun updateInfo(id: Long, info: ProductSkuInfo): Boolean = translateConstraintViolation {
        queryFactory.update(productSkuEntity)
            .set(productSkuEntity.skuCode, info.skuCode)
            .set(productSkuEntity.price, info.price)
            .where(productSkuEntity.id.eq(id))
            .execute() == 1L
    }

    override fun updateStatus(id: Long, status: ProductSkuStatus): Boolean = queryFactory.update(productSkuEntity)
        .set(productSkuEntity.status, status)
        .where(productSkuEntity.id.eq(id))
        .execute() == 1L

    override fun adjustStock(id: Long, delta: Int): Boolean = entityManager
        .createNativeQuery(
            """
            UPDATE product_sku SET stock = stock + :delta
            WHERE id = :id AND stock >= -:delta AND stock <= 2147483647 - :delta
            """,
        )
        .setParameter("delta", delta)
        .setParameter("id", id)
        .executeUpdate() == 1

    private fun findOptionValueNames(ids: Set<Long>): Map<Long, String> = queryFactory
        .select(productOptionValueEntity.id, productOptionValueEntity.name)
        .from(productOptionValueEntity)
        .where(productOptionValueEntity.id.`in`(ids))
        .fetch()
        .associate { checkNotNull(it.get(productOptionValueEntity.id)) to checkNotNull(it.get(productOptionValueEntity.name)) }
}
