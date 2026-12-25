package com.pona.product.application

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode
import com.pona.product.domain.model.CategoryInput
import com.pona.product.domain.model.CategoryTree
import com.pona.product.domain.repository.CategoryRepository
import com.pona.product.domain.repository.ProductRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CategoryService(
    private val categories: CategoryRepository,
    private val products: ProductRepository,
) {
    @Transactional(readOnly = true)
    fun findTree(): CategoryTree = categories.findTree()

    @Transactional
    fun create(input: CategoryInput): Long {
        input.parentId?.let {
            categories.findTree().requireParentOfNew(it)
            requireNoProducts(it)
        }
        return categories.create(input)
    }

    @Transactional
    fun update(id: Long, input: CategoryInput) {
        val tree = categories.findTree()
        tree.requireExists(id)
        input.parentId?.let {
            tree.requireParentOf(id, it)
            requireNoProducts(it)
        }
        categories.update(id, input)
    }

    @Transactional
    fun delete(id: Long) {
        if (!categories.delete(id)) throw BaseException(ErrorCode.CATEGORY_NOT_FOUND)
    }

    private fun requireNoProducts(parentId: Long) {
        if (products.existsByCategoryId(parentId)) {
            throw BaseException(ErrorCode.INVALID_CATEGORY_PARENT, "상품이 있는 카테고리는 상위 카테고리로 지정할 수 없습니다")
        }
    }
}
