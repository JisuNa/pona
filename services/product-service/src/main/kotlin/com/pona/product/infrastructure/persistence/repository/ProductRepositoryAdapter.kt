package com.pona.product.infrastructure.persistence.repository

import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductPage
import com.pona.product.domain.model.ProductStatus
import com.pona.product.domain.repository.ProductRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Repository

@Repository
class ProductRepositoryAdapter(
    private val products: JpaProductRepository,
) : ProductRepository {
    override fun findOnSale(categoryId: Long?, keyword: String?, query: PageQuery): ProductPage {
        val pattern = keyword?.let { "%${it.replace("!", "!!").replace("%", "!%").replace("_", "!_")}%" }
        val result = products.findOnSale(ProductStatus.ON_SALE, categoryId, pattern, PageRequest.of(query.page, query.size))
        return ProductPage(result.content, query, result.totalElements)
    }

    override fun findOnSaleById(id: Long): Product? = products.findByIdAndStatus(id, ProductStatus.ON_SALE)?.toDomain()
}
