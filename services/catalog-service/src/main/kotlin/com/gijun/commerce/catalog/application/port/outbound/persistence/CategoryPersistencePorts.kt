package com.gijun.commerce.catalog.application.port.outbound.persistence

import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.contracts.vo.CategoryId

interface CategoryQueryPersistencePort {
    fun findAll(): List<CategoryModel>

    fun findAllActive(): List<CategoryModel>

    fun findActiveById(categoryId: CategoryId): CategoryModel?
}

interface CategoryCommandPersistencePort {
    fun nextCategoryId(): CategoryId

    fun findByIdForShare(categoryId: CategoryId): CategoryModel?

    fun findByIdForUpdate(categoryId: CategoryId): CategoryModel?

    fun existsActiveChild(categoryId: CategoryId): Boolean

    fun insert(category: CategoryModel)

    fun update(category: CategoryModel)
}
