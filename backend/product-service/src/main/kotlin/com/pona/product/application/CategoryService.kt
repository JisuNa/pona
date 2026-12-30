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
    private val categoryRepository: CategoryRepository,
    private val productRepository: ProductRepository,
) {
    @Transactional(readOnly = true)
    fun getCategories(): CategoryTree = categoryRepository.findTree()

    @Transactional
    fun addCategory(input: CategoryInput): Long {
        input.parentId?.let {
            categoryRepository.findTree().requireParentOfNew(it)
            requireNoProducts(it)
        }
        return categoryRepository.create(input)
    }

    @Transactional
    fun updateCategory(id: Long, input: CategoryInput) {
        val tree = categoryRepository.findTree()
        tree.requireExists(id)
        input.parentId?.let {
            tree.requireParentOf(id, it)
            requireNoProducts(it)
        }
        categoryRepository.update(id, input)
    }

    @Transactional
    fun deleteCategory(id: Long) {
        if (!categoryRepository.delete(id)) throw BaseException(ErrorCode.CATEGORY_NOT_FOUND)
    }

    private fun requireNoProducts(parentId: Long) {
        if (productRepository.existsByCategoryId(parentId)) {
            throw BaseException(ErrorCode.INVALID_CATEGORY_PARENT, "상품이 있는 카테고리는 상위 카테고리로 지정할 수 없습니다")
        }
    }
}
