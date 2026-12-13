package com.gijun.commerce.catalog.application.dto.result

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId

data class AdminCategoryNodeResult(
    val categoryId: CategoryId,
    val parentId: CategoryId?,
    val depth: Int,
    val name: CategoryName,
    val status: CategoryStatus,
    val children: List<AdminCategoryNodeResult>,
) {
    companion object {
        fun forestOf(categories: List<CategoryModel>): List<AdminCategoryNodeResult> {
            val byParent = categories.groupBy { it.parentId }

            fun nodesUnder(parentId: CategoryId?): List<AdminCategoryNodeResult> =
                byParent[parentId].orEmpty().map { category ->
                    AdminCategoryNodeResult(
                        categoryId = category.categoryId,
                        parentId = category.parentId,
                        depth = category.depth,
                        name = category.name,
                        status = category.status,
                        children = nodesUnder(category.categoryId),
                    )
                }
            return nodesUnder(null)
        }
    }
}
