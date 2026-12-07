package com.gijun.commerce.client.core.model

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
