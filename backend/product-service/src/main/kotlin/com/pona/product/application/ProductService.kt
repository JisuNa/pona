package com.pona.product.application

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.domain.model.PageQuery
import com.pona.product.domain.model.PageResult
import com.pona.product.domain.model.Product
import com.pona.product.domain.model.ProductSort
import com.pona.product.domain.model.ProductSummary
import com.pona.product.domain.repository.BrandRepository
import com.pona.product.domain.repository.CategoryRepository
import com.pona.product.domain.repository.ProductRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductService(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val brandRepository: BrandRepository,
) {
    @Transactional(readOnly = true)
    fun searchProducts(keyword: String, sort: ProductSort, page: Int, size: Int): PageResult<ProductSummary> {
        val trimmed = keyword.trim()
        if (trimmed.codePointCount(0, trimmed.length) !in 1..KEYWORD_MAX_LENGTH) {
            throw BaseException(ErrorCode.INVALID_INPUT, "검색어는 1~${KEYWORD_MAX_LENGTH}자여야 합니다")
        }
        return productRepository.findOnSaleByKeyword(trimmed, sort, PageQuery(page, size))
    }

    @Transactional(readOnly = true)
    fun getProductsByCategory(categoryId: Long, sort: ProductSort, page: Int, size: Int): PageResult<ProductSummary> {
        val query = PageQuery(page, size)
        val categoryIds = categoryRepository.findTree().subtreeIds(categoryId)
            ?: throw BaseException(ErrorCode.CATEGORY_NOT_FOUND)
        return productRepository.findOnSaleByCategoryIds(categoryIds, sort, query)
    }

    @Transactional(readOnly = true)
    fun getProductsByBrand(brandId: Long, sort: ProductSort, page: Int, size: Int): PageResult<ProductSummary> {
        val query = PageQuery(page, size)
        if (!brandRepository.existsById(brandId)) throw BaseException(ErrorCode.BRAND_NOT_FOUND)
        return productRepository.findOnSaleByBrandId(brandId, sort, query)
    }

    @Transactional(readOnly = true)
    fun getProduct(id: Long): Product = productRepository.findById(id)?.onSaleOnly()
        ?: throw BaseException(ErrorCode.PRODUCT_NOT_FOUND)

    companion object {
        private const val KEYWORD_MAX_LENGTH = 255
    }
}
