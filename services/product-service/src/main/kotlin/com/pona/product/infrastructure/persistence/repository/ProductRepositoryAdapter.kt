package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductPage
import com.pona.product.domain.model.ProductStatus
import com.pona.product.domain.repository.ProductRepository
import com.pona.product.infrastructure.persistence.entity.QProductEntity.Companion.productEntity
import com.pona.product.infrastructure.persistence.entity.QProductOptionEntity.Companion.productOptionEntity
import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.PageRequest
import org.springframework.data.support.PageableExecutionUtils
import org.springframework.stereotype.Repository

@Repository
class ProductRepositoryAdapter(
    private val products: JpaProductRepository,
    private val queryFactory: JPAQueryFactory,
) : ProductRepository {
    override fun findOnSale(categoryId: Long?, keyword: String?, query: PageQuery): ProductPage {
        val conditions = listOfNotNull(
            productEntity.status.eq(ProductStatus.ON_SALE),
            categoryId?.let { productEntity.categoryId.eq(it) },
            keyword?.let { productEntity.name.like("%${it.replace("!", "!!").replace("%", "!%").replace("_", "!_")}%", '!') },
        ).toTypedArray()
        val items = queryFactory
            .select(
                Projections.constructor(
                    ProductPage.Summary::class.java,
                    productEntity.id,
                    productEntity.categoryId,
                    productEntity.name,
                    productOptionEntity.price.min(),
                ),
            )
            .from(productEntity)
            .join(productEntity.options, productOptionEntity)
            .where(*conditions)
            .groupBy(productEntity.id, productEntity.categoryId, productEntity.name)
            .orderBy(productEntity.id.desc())
            .offset(query.page.toLong() * query.size)
            .limit(query.size.toLong())
            .fetch()
        val page = PageableExecutionUtils.getPage(items, PageRequest.of(query.page, query.size)) {
            queryFactory.select(productEntity.count()).from(productEntity).where(*conditions).fetchOne() ?: 0
        }
        return ProductPage(page.content, query, page.totalElements)
    }

    override fun findOnSaleById(id: Long): Product? = products.findByIdAndStatus(id, ProductStatus.ON_SALE)?.toDomain()
}
