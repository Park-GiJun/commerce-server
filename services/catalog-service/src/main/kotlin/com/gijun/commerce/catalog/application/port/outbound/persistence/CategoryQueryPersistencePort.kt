package com.gijun.commerce.catalog.application.port.outbound.persistence

import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.contracts.vo.CategoryId

interface CategoryQueryPersistencePort {
    suspend fun findAllActive(): List<CategoryModel>

    suspend fun findActiveById(categoryId: CategoryId): CategoryModel?
}
