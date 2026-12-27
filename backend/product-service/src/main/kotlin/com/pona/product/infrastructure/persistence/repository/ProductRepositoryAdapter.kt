package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.model.NewProduct
import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.PageResult
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductAdminSummary
import com.pona.product.domain.model.ProductInfo
import com.pona.product.domain.model.ProductOptionGroupInput
import com.pona.product.domain.model.ProductSkuStatus
import com.pona.product.domain.model.ProductSort
import com.pona.product.domain.model.ProductStatus
import com.pona.product.domain.model.ProductSummary
import com.pona.product.domain.repository.ProductRepository
import com.pona.product.infrastructure.persistence.entity.ProductEntity
import com.pona.product.infrastructure.persistence.entity.ProductOptionGroupEntity
import com.pona.product.infrastructure.persistence.entity.ProductOptionValueEntity
import com.pona.product.infrastructure.persistence.entity.ProductSkuEntity
import com.pona.product.infrastructure.persistence.entity.QBrandEntity.Companion.brandEntity
import com.pona.product.infrastructure.persistence.entity.QProductEntity.Companion.productEntity
import com.pona.product.infrastructure.persistence.entity.QProductOptionGroupEntity.Companion.productOptionGroupEntity
import com.pona.product.infrastructure.persistence.entity.QProductOptionValueEntity.Companion.productOptionValueEntity
import com.pona.product.infrastructure.persistence.entity.QProductSkuEntity.Companion.productSkuEntity
import com.querydsl.core.types.Projections
import com.querydsl.core.types.dsl.BooleanExpression
import com.querydsl.core.types.dsl.CaseBuilder
import com.querydsl.jpa.impl.JPAQueryFactory
import jakarta.persistence.EntityManager
import org.springframework.data.domain.PageRequest
import org.springframework.data.support.PageableExecutionUtils
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper

@Repository
class ProductRepositoryAdapter(
    private val queryFactory: JPAQueryFactory,
    private val entityManager: EntityManager,
    private val jsonMapper: JsonMapper,
) : ProductRepository {
    override fun findOnSaleByKeyword(keyword: String, sort: ProductSort, query: PageQuery): PageResult<ProductSummary> =
        findOnSale(productEntity.name.contains(keyword), sort, query)

    override fun findOnSaleByCategoryIds(categoryIds: Set<Long>, sort: ProductSort, query: PageQuery): PageResult<ProductSummary> =
        findOnSale(productEntity.categoryId.`in`(categoryIds), sort, query)

    override fun findOnSaleByBrandId(brandId: Long, sort: ProductSort, query: PageQuery): PageResult<ProductSummary> =
        findOnSale(productEntity.brandId.eq(brandId), sort, query)

    override fun findById(id: Long): Product? = queryFactory
        .select(productEntity, brandEntity.name)
        .from(productEntity)
        .join(brandEntity).on(brandEntity.id.eq(productEntity.brandId))
        .where(productEntity.id.eq(id))
        .fetchOne()
        ?.let { checkNotNull(it.get(productEntity)).toDomain(checkNotNull(it.get(brandEntity.name))) }

    override fun findAll(
        categoryIds: Set<Long>?,
        status: ProductStatus?,
        keyword: String?,
        query: PageQuery,
    ): PageResult<ProductAdminSummary> {
        val conditions = arrayOf(
            categoryIds?.let { productEntity.categoryId.`in`(it) },
            status?.let { productEntity.status.eq(it) },
            keyword?.let { productEntity.name.contains(it) },
        )
        val onSalePrice = CaseBuilder()
            .`when`(productSkuEntity.status.eq(ProductSkuStatus.ON_SALE)).then(productSkuEntity.price)
            .otherwise(null as Long?)
        val items = queryFactory
            .select(
                Projections.constructor(
                    ProductAdminSummary::class.java,
                    productEntity.id,
                    productEntity.categoryId,
                    productEntity.name,
                    productEntity.status,
                    onSalePrice.min(),
                    productSkuEntity.stock.sumLong().coalesce(0L),
                ),
            )
            .from(productEntity)
            .leftJoin(productEntity.skus, productSkuEntity)
            .where(*conditions)
            .groupBy(productEntity.id, productEntity.categoryId, productEntity.name, productEntity.status)
            .orderBy(productEntity.id.desc())
            .offset(query.page.toLong() * query.size)
            .limit(query.size.toLong())
            .fetch()
        val total = queryFactory.select(productEntity.count()).from(productEntity).where(*conditions).fetchOne() ?: 0
        return PageResult(items, query, total)
    }

    override fun existsByCategoryId(categoryId: Long): Boolean = queryFactory
        .selectOne()
        .from(productEntity)
        .where(productEntity.categoryId.eq(categoryId))
        .fetchFirst() != null

    override fun findOptionNameKeys(names: List<String>): List<Int> = entityManager
        .createNativeQuery(
            """
            SELECT DENSE_RANK() OVER (ORDER BY t.name)
            FROM JSON_TABLE(:names, '$[*]' COLUMNS (
                position FOR ORDINALITY,
                name VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci PATH '$'
            )) t
            ORDER BY t.position
            """,
        )
        .setParameter("names", jsonMapper.writeValueAsString(names))
        .resultList
        .map { (it as Number).toInt() }

    override fun create(product: NewProduct): Long = translateConstraintViolation {
        val groups = product.optionGroups.map { group ->
            ProductOptionGroupEntity(
                group.name,
                group.values.mapIndexed { index, value -> ProductOptionValueEntity.of(value, index) }.toMutableList(),
            )
        }
        val entity = ProductEntity(
            product.info.categoryId,
            product.info.brandId,
            product.info.name,
            product.info.description,
            product.info.imageUrl,
            product.status,
            groups.toMutableList(),
        )
        entityManager.persist(entity)
        product.skus.forEach { sku ->
            val valueIdsByGroupId = groups.zip(sku.optionValues).associate { (group, name) ->
                checkNotNull(group.id) to checkNotNull(group.values.first { it.name == name }.id)
            }
            entity.skus.add(ProductSkuEntity.of(sku.sku, valueIdsByGroupId))
        }
        entityManager.flush()
        checkNotNull(entity.id)
    }

    override fun updateInfo(id: Long, info: ProductInfo): Boolean = translateConstraintViolation {
        queryFactory.update(productEntity)
            .set(productEntity.categoryId, info.categoryId)
            .set(productEntity.brandId, info.brandId)
            .set(productEntity.name, info.name)
            .set(productEntity.description, info.description)
            .set(productEntity.imageUrl, info.imageUrl)
            .where(productEntity.id.eq(id))
            .execute() == 1L
    }

    override fun updateStatus(id: Long, status: ProductStatus): Boolean = queryFactory.update(productEntity)
        .set(productEntity.status, status)
        .where(productEntity.id.eq(id))
        .execute() == 1L

    override fun updateOptionGroups(groups: List<ProductOptionGroupInput>) = translateConstraintViolation {
        groups.sortedBy { it.id }.forEach { group ->
            queryFactory.update(productOptionGroupEntity)
                .set(productOptionGroupEntity.name, group.name)
                .where(productOptionGroupEntity.id.eq(group.id))
                .execute()
            group.values.forEachIndexed { index, value ->
                if (value.id == null) {
                    entityManager.find(ProductOptionGroupEntity::class.java, group.id).values
                        .add(ProductOptionValueEntity.of(value, index))
                } else {
                    updateOptionValue(value, index)
                }
            }
        }
        entityManager.flush()
        entityManager.clear()
    }

    private fun updateOptionValue(value: ProductOptionGroupInput.Value, sortOrder: Int) {
        queryFactory.update(productOptionValueEntity)
            .set(productOptionValueEntity.name, value.name)
            .set(productOptionValueEntity.imageUrl, value.imageUrl)
            .set(productOptionValueEntity.colorCode, value.colorCode)
            .set(productOptionValueEntity.sortOrder, sortOrder)
            .where(productOptionValueEntity.id.eq(value.id))
            .execute()
    }

    private fun findOnSale(filter: BooleanExpression, sort: ProductSort, query: PageQuery): PageResult<ProductSummary> {
        val conditions = arrayOf(
            productEntity.status.eq(ProductStatus.ON_SALE),
            productSkuEntity.status.eq(ProductSkuStatus.ON_SALE),
            filter,
        )
        val inStockPrice = CaseBuilder()
            .`when`(productSkuEntity.stock.gt(0)).then(productSkuEntity.price)
            .otherwise(null as Long?)
        val price = inStockPrice.min().coalesce(productSkuEntity.price.min())
        val order = when (sort) {
            ProductSort.LATEST -> arrayOf(productEntity.id.desc())
            ProductSort.PRICE_ASC -> arrayOf(price.asc(), productEntity.id.desc())
            ProductSort.PRICE_DESC -> arrayOf(price.desc(), productEntity.id.desc())
        }
        val items = queryFactory
            .select(
                Projections.constructor(
                    ProductSummary::class.java,
                    productEntity.id,
                    productEntity.categoryId,
                    brandEntity.id,
                    brandEntity.name,
                    productEntity.name,
                    productEntity.imageUrl,
                    price,
                    productSkuEntity.stock.max().eq(0),
                ),
            )
            .from(productEntity)
            .join(productEntity.skus, productSkuEntity)
            .join(brandEntity).on(brandEntity.id.eq(productEntity.brandId))
            .where(*conditions)
            .groupBy(
                productEntity.id,
                productEntity.categoryId,
                brandEntity.id,
                brandEntity.name,
                productEntity.name,
                productEntity.imageUrl,
            )
            .orderBy(*order)
            .offset(query.page.toLong() * query.size)
            .limit(query.size.toLong())
            .fetch()
        val page = PageableExecutionUtils.getPage(items, PageRequest.of(query.page, query.size)) {
            queryFactory.select(productEntity.countDistinct()).from(productEntity)
                .join(productEntity.skus, productSkuEntity)
                .where(*conditions)
                .fetchOne() ?: 0
        }
        return PageResult(page.content, query, page.totalElements)
    }
}
