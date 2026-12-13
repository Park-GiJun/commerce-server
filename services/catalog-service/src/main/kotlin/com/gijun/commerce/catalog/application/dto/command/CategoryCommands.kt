package com.gijun.commerce.catalog.application.dto.command

import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.UserId

data class CreateCategoryCommand(
    val parentId: CategoryId?,
    val name: CategoryName,
    val actorId: UserId,
)

data class RenameCategoryCommand(
    val categoryId: CategoryId,
    val newName: CategoryName,
    val actorId: UserId,
)

data class DeactivateCategoryCommand(
    val categoryId: CategoryId,
    val actorId: UserId,
)
