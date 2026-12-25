package com.pona.product.interfaces.web.response

import com.pona.product.domain.model.Category
import com.pona.product.domain.model.CategoryTree

data class CategoryListResponse(
    val items: List<Item>,
) {
    data class Item(
        val id: Long,
        val name: String,
        val sortOrder: Int,
        val children: List<Item>,
    )

    companion object {
        fun from(tree: CategoryTree): CategoryListResponse = CategoryListResponse(tree.roots.map { item(it, tree) })

        private fun item(category: Category, tree: CategoryTree): Item =
            Item(category.id, category.name, category.sortOrder, tree.childrenOf(category.id).map { item(it, tree) })
    }
}
