package com.pona.product.infrastructure.persistence

import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductPage
import com.pona.product.domain.model.ProductStatus
import com.pona.product.domain.repository.ProductRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Repository

@Repository
class JpaProductRepository(
    private val products: SpringDataProductRepository,
) : ProductRepository {
    override fun findOnSale(categoryId: Long?, keyword: String?, page: Int, size: Int): ProductPage {
        val pattern = keyword?.let { "%${it.replace("!", "!!").replace("%", "!%").replace("_", "!_")}%" }
        val result = products.findOnSale(ProductStatus.ON_SALE, categoryId, pattern, PageRequest.of(page, size))
        return ProductPage(result.content, page, size, result.totalElements)
    }

    override fun findOnSaleById(id: Long): Product? = products.findByIdAndStatus(id, ProductStatus.ON_SALE)?.toDomain()
}
