package com.pona.product.application

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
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
        if (page < 0 || size !in 1..100 || page.toLong() * size > Int.MAX_VALUE) {
            throw BaseException(ErrorCode.INVALID_INPUT, "page는 0 이상, size는 1~100이며 조회 위치는 ${Int.MAX_VALUE} 이하여야 합니다")
        }
        return products.findOnSale(categoryId, keyword, page, size)
    }

    @Transactional(readOnly = true)
    fun findOnSaleById(id: Long): Product = products.findOnSaleById(id)
        ?: throw BaseException(ErrorCode.PRODUCT_NOT_FOUND)
}
