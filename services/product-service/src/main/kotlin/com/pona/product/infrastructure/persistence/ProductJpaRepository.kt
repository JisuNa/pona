package com.pona.product.infrastructure.persistence

import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductPage
import com.pona.product.domain.model.ProductStatus
import com.pona.product.domain.repository.ProductRepository as DomainProductRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Repository

@Repository
class ProductJpaRepository(
    private val products: ProductRepository,
) : DomainProductRepository {
    override fun findOnSale(categoryId: Long?, keyword: String?, query: PageQuery): ProductPage {
        val pattern = keyword?.let { "%${it.replace("!", "!!").replace("%", "!%").replace("_", "!_")}%" }
        val result = products.findOnSale(ProductStatus.ON_SALE, categoryId, pattern, PageRequest.of(query.page, query.size))
        return ProductPage(result.content, query, result.totalElements)
    }

    override fun findOnSaleById(id: Long): Product? = products.findByIdAndStatus(id, ProductStatus.ON_SALE)?.toDomain()
}
