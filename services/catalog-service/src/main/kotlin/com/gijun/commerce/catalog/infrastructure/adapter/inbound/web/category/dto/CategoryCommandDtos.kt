package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.result.CreateCategoryResult
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.catalog.shared.web.common.requestValue
import com.gijun.commerce.contracts.vo.CategoryId

data class CreateCategoryRequest(
    val parentId: String? = null,
    val name: String? = null,
) {
    fun toCommand(): CreateCategoryCommand =
        CreateCategoryCommand(
            parentId = requestValue("parentId") { parentId?.let(::CategoryId) },
            name = requestValue("name") { CategoryName.of(requireNotNull(name) { "분류 이름이 없다" }) },
        )
}

data class CreateCategoryResponse(
    val categoryId: String,
) {
    companion object {
        fun from(result: CreateCategoryResult): CreateCategoryResponse = CreateCategoryResponse(result.categoryId.value)
    }
}
