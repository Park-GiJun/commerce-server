package com.gijun.commerce.catalog.application.port.outbound.persistence

import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.contracts.vo.CategoryId

interface CategoryQueryPersistencePort {
    suspend fun findAll(): List<CategoryModel>

    suspend fun findAllActive(): List<CategoryModel>

    suspend fun findActiveById(categoryId: CategoryId): CategoryModel?
}

interface CategoryCommandPersistencePort {
    suspend fun nextCategoryId(): CategoryId

    suspend fun findByIdForShare(categoryId: CategoryId): CategoryModel?

    suspend fun findByIdForUpdate(categoryId: CategoryId): CategoryModel?

    suspend fun existsActiveChild(categoryId: CategoryId): Boolean

    suspend fun insert(category: CategoryModel)

    suspend fun update(category: CategoryModel)
}
