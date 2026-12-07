package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto

import com.gijun.commerce.catalog.application.dto.result.CategoryNodeResult

data class CategoryNodeResponse(
    val categoryId: String,
    val name: String,
    val depth: Int,
    val parentId: String?,
    val children: List<CategoryNodeResponse>,
) {
    companion object {
        fun from(result: CategoryNodeResult): CategoryNodeResponse =
            CategoryNodeResponse(
                categoryId = result.categoryId.value,
                name = result.name.value,
                depth = result.depth,
                parentId = result.parentId?.value,
                children = result.children.map(::from),
            )
    }
}
