package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.model.ProductPage
import com.pona.product.domain.model.ProductStatus
import com.pona.product.infrastructure.persistence.entity.ProductEntity
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface JpaProductRepository : JpaRepository<ProductEntity, Long> {
    @Query(
        value = """
            select new com.pona.product.domain.model.ProductPage${'$'}Summary(p.id, p.categoryId, p.name, min(o.price))
            from ProductEntity p join p.options o
            where p.status = :status
              and (:categoryId is null or p.categoryId = :categoryId)
              and (:keyword is null or p.name like :keyword escape '!')
            group by p.id, p.categoryId, p.name
            order by p.id desc
        """,
        countQuery = """
            select count(p) from ProductEntity p
            where p.status = :status
              and (:categoryId is null or p.categoryId = :categoryId)
              and (:keyword is null or p.name like :keyword escape '!')
        """,
    )
    fun findOnSale(status: ProductStatus, categoryId: Long?, keyword: String?, pageable: Pageable): Page<ProductPage.Summary>

    @EntityGraph(attributePaths = ["options"])
    fun findByIdAndStatus(id: Long, status: ProductStatus): ProductEntity?
}
