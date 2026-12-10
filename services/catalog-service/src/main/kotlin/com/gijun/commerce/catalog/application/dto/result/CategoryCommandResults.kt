package com.gijun.commerce.catalog.application.dto.result

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.contracts.vo.CategoryId

data class CreateCategoryResult(
    val categoryId: CategoryId,
) {
    companion object {
        fun from(model: CategoryModel): CreateCategoryResult = CreateCategoryResult(model.categoryId)
    }
}

data class RenameCategoryResult(
    val categoryId: CategoryId,
) {
    companion object {
        fun from(model: CategoryModel): RenameCategoryResult = RenameCategoryResult(model.categoryId)
    }
}

data class DeactivateCategoryResult(
    val categoryId: CategoryId,
    val status: CategoryStatus,
) {
    companion object {
        fun from(model: CategoryModel): DeactivateCategoryResult = DeactivateCategoryResult(model.categoryId, model.status)
    }
}
