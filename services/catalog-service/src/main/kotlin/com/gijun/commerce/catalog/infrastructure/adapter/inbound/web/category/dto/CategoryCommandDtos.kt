package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.RenameCategoryCommand
import com.gijun.commerce.catalog.application.dto.result.CreateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.DeactivateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.RenameCategoryResult
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.shared.web.common.requestValue
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.UserId

data class CreateCategoryRequest(
    val parentId: String? = null,
    val name: String? = null,
) {
    fun toCommand(actorId: UserId): CreateCategoryCommand =
        CreateCategoryCommand(
            parentId = requestValue("parentId") { parentId?.let(::CategoryId) },
            name = requestValue("name") { CategoryName.of(requireNotNull(name) { "분류 이름이 없다" }) },
            actorId = actorId,
        )
}

data class RenameCategoryRequest(
    val name: String? = null,
) {
    fun toCommand(
        categoryId: String,
        actorId: UserId,
    ): RenameCategoryCommand =
        RenameCategoryCommand(
            categoryId = requestValue("categoryId") { CategoryId(categoryId) },
            newName = requestValue("name") { CategoryName.of(requireNotNull(name) { "분류 이름이 없다" }) },
            actorId = actorId,
        )
}

data class CreateCategoryResponse(
    val categoryId: String,
) {
    companion object {
        fun from(result: CreateCategoryResult): CreateCategoryResponse = CreateCategoryResponse(result.categoryId.value)
    }
}

data class RenameCategoryResponse(
    val categoryId: String,
) {
    companion object {
        fun from(result: RenameCategoryResult): RenameCategoryResponse = RenameCategoryResponse(result.categoryId.value)
    }
}

data class DeactivateCategoryResponse(
    val categoryId: String,
    val status: String,
) {
    companion object {
        fun from(result: DeactivateCategoryResult): DeactivateCategoryResponse =
            DeactivateCategoryResponse(result.categoryId.value, result.status.name)
    }
}
