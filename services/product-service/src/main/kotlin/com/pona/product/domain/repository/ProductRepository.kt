package com.pona.product.domain.repository

import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductPage

interface ProductRepository {
    fun findOnSale(categoryId: Long?, keyword: String?, page: Int, size: Int): ProductPage

    fun findOnSaleById(id: Long): Product?
}
