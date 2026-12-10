package com.gijun.commerce.catalog.application.dto.command

import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId

data class CreateCategoryCommand(
    val parentId: CategoryId?,
    val name: CategoryName,
)

data class RenameCategoryCommand(
    val categoryId: CategoryId,
    val newName: CategoryName,
)

data class DeactivateCategoryCommand(
    val categoryId: CategoryId,
)
