package com.gijun.commerce.catalog.application.port.outbound.persistence

import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.contracts.vo.CategoryId

interface CategoryCommandPersistencePort {
    suspend fun nextCategoryId(): CategoryId

    suspend fun findByIdForShare(categoryId: CategoryId): CategoryModel?

    suspend fun insert(category: CategoryModel)
}
