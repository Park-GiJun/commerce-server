package com.gijun.commerce.catalog.application.dto.result

import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.contracts.vo.CategoryId

data class CreateCategoryResult(
    val categoryId: CategoryId,
) {
    companion object {
        fun from(model: CategoryModel): CreateCategoryResult = CreateCategoryResult(model.categoryId)
    }
}
