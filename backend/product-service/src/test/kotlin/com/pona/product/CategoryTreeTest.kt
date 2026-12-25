package com.pona.product

import com.pona.product.domain.model.Category
import com.pona.product.domain.model.CategoryTree
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CategoryTreeTest {
    @Test
    fun `상위 카테고리가 순환해도 하위 카테고리를 한 번씩만 찾는다`() {
        val tree = CategoryTree(listOf(Category(1, 2, "상의", 0), Category(2, 1, "하의", 0)))

        assertEquals(setOf(1L, 2L), tree.subtreeIds(1))
    }
}
