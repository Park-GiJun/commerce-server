package com.gijun.commerce.client.core.model

import com.gijun.commerce.client.contract.CategoryStatus
import com.gijun.commerce.client.contract.CommerceRules

object CategoryTree {
    fun path(
        tree: List<Category>,
        categoryId: String,
    ): List<Category> {
        tree.forEach { node ->
            if (node.categoryId == categoryId) return listOf(node)
            val below = path(node.children, categoryId)
            if (below.isNotEmpty()) return listOf(node) + below
        }
        return emptyList()
    }

    fun flatten(tree: List<Category>): List<Category> = tree.flatMap { listOf(it) + flatten(it.children) }

    fun countBelow(
        category: Category,
        depth: Int,
    ): Int = flatten(category.children).count { it.depth == depth }

    fun activeLeaves(tree: List<Category>): List<Category> =
        flatten(tree).filter { it.depth == CommerceRules.CATEGORY_MAX_DEPTH && it.status == CategoryStatus.ACTIVE }

    fun pathName(
        tree: List<Category>,
        categoryId: String,
    ): String = path(tree, categoryId).joinToString(PATH_SEPARATOR) { it.name }

    const val PATH_SEPARATOR = " > "

    fun siblings(
        tree: List<Category>,
        path: List<Category>,
    ): List<Category> = if (path.size < 2) tree else path[path.size - 2].children

    fun narrowing(
        tree: List<Category>,
        path: List<Category>,
    ): List<Category> {
        val current = path.lastOrNull() ?: return tree
        return current.children.ifEmpty { siblings(tree, path) }
    }
}
