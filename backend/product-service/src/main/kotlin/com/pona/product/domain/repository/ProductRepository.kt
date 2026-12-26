package com.pona.product.domain.repository

import com.pona.product.domain.model.NewProduct
import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.PageResult
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductAdminSummary
import com.pona.product.domain.model.ProductInfo
import com.pona.product.domain.model.ProductOptionGroupInput
import com.pona.product.domain.model.ProductSort
import com.pona.product.domain.model.ProductStatus
import com.pona.product.domain.model.ProductSummary

interface ProductRepository {
    fun findOnSaleByKeyword(keyword: String, sort: ProductSort, query: PageQuery): PageResult<ProductSummary>

    fun findOnSaleByCategoryIds(categoryIds: Set<Long>, sort: ProductSort, query: PageQuery): PageResult<ProductSummary>

    fun findOnSaleByBrandId(brandId: Long, sort: ProductSort, query: PageQuery): PageResult<ProductSummary>

    fun findById(id: Long): Product?

    fun findAll(categoryIds: Set<Long>?, status: ProductStatus?, keyword: String?, query: PageQuery): PageResult<ProductAdminSummary>

    fun existsByCategoryId(categoryId: Long): Boolean

    fun findOptionNameKeys(names: List<String>): List<Int>

    fun create(product: NewProduct): Long

    fun updateInfo(id: Long, info: ProductInfo): Boolean

    fun updateStatus(id: Long, status: ProductStatus): Boolean

    fun updateOptionGroups(groups: List<ProductOptionGroupInput>)
}
