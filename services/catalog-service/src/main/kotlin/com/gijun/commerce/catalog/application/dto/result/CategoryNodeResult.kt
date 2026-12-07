package com.gijun.commerce.catalog.application.dto.result

import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId

data class CategoryNodeResult(
    val categoryId: CategoryId,
    val parentId: CategoryId?,
    val depth: Int,
    val name: CategoryName,
    val children: List<CategoryNodeResult>,
) {
    companion object {
        fun forestOf(categories: List<CategoryModel>): List<CategoryNodeResult> {
            val byParent = categories.groupBy { it.parentId }

            fun nodesUnder(parentId: CategoryId?): List<CategoryNodeResult> =
                byParent[parentId].orEmpty().map { category ->
                    CategoryNodeResult(
                        categoryId = category.categoryId,
                        parentId = category.parentId,
                        depth = category.depth,
                        name = category.name,
                        children = nodesUnder(category.categoryId),
                    )
                }
            return nodesUnder(null)
        }
    }
}
