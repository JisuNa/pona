package com.pona.product.application

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductPage
import com.pona.product.domain.repository.ProductRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductService(
    private val products: ProductRepository,
) {
    @Transactional(readOnly = true)
    fun findOnSale(categoryId: Long?, keyword: String?, page: Int, size: Int): ProductPage {
        return products.findOnSale(categoryId, keyword, PageQuery(page, size))
    }

    @Transactional(readOnly = true)
    fun findOnSaleById(id: Long): Product = products.findOnSaleById(id)
        ?: throw BaseException(ErrorCode.PRODUCT_NOT_FOUND)
}
