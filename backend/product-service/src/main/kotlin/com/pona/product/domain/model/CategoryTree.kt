package com.pona.product.domain.model

import com.pona.product.domain.exception.BaseException
import com.pona.product.domain.exception.ErrorCode

class CategoryTree(categories: List<Category>) {
    private val parentIds = categories.associate { it.id to it.parentId }
    private val childrenByParentId = categories
        .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        .groupBy { it.parentId }

    val roots: List<Category> get() = childrenByParentId[null].orEmpty()

    fun childrenOf(id: Long): List<Category> = childrenByParentId[id].orEmpty()

    fun requireExists(id: Long) {
        if (id !in parentIds) throw BaseException(ErrorCode.CATEGORY_NOT_FOUND)
    }

    fun requireLeaf(id: Long) {
        requireExists(id)
        if (childrenOf(id).isNotEmpty()) throw BaseException(ErrorCode.CATEGORY_NOT_LEAF)
    }

    fun requireParentOfNew(parentId: Long) {
        requireExists(parentId)
        requireDepth(depthOf(parentId) + 1)
    }

    fun requireParentOf(id: Long, parentId: Long) {
        requireExists(parentId)
        if (parentId in subtreeIds(id).orEmpty()) {
            throw BaseException(ErrorCode.INVALID_CATEGORY_PARENT, "자기 자신이나 자기 하위 카테고리 아래로 옮길 수 없습니다")
        }
        requireDepth(depthOf(parentId) + heightOf(id))
    }

    fun subtreeIds(id: Long): Set<Long>? {
        if (id !in parentIds) return null
        val visited = linkedSetOf<Long>()
        fun visit(current: Long) {
            if (visited.add(current)) childrenOf(current).forEach { visit(it.id) }
        }
        visit(id)
        return visited
    }

    private fun requireDepth(depth: Int) {
        if (depth > MAX_DEPTH) {
            throw BaseException(ErrorCode.INVALID_CATEGORY_PARENT, "카테고리는 하위까지 합쳐 ${MAX_DEPTH}단계를 넘을 수 없습니다")
        }
    }

    private fun depthOf(id: Long): Int {
        val visited = mutableSetOf<Long>()
        var current: Long? = id
        while (current != null && visited.add(current)) current = parentIds[current]
        return visited.size
    }

    private fun heightOf(id: Long): Int {
        val visited = mutableSetOf<Long>()
        var level = listOf(id)
        var height = 0
        while (level.isNotEmpty()) {
            height++
            visited += level
            level = level.flatMap { childrenOf(it) }.map { it.id }.filter { it !in visited }
        }
        return height
    }

    companion object {
        private const val MAX_DEPTH = 3
    }
}
