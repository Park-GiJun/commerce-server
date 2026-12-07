package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category

import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryQueryPersistencePort
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.contracts.vo.CategoryId
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.springframework.stereotype.Component

@Component
class CategoryQueryPersistenceAdapter : CategoryQueryPersistencePort {
    override suspend fun findAllActive(): List<CategoryModel> =
        CategoryTable
            .selectAll()
            .where { CategoryTable.status eq CategoryStatus.ACTIVE }
            .orderBy(CategoryTable.createdAt to SortOrder.ASC, CategoryTable.categoryId to SortOrder.ASC)
            .map(CategoryTable::toModel)
            .toList()

    override suspend fun findActiveById(categoryId: CategoryId): CategoryModel? =
        CategoryTable
            .selectAll()
            .where { (CategoryTable.categoryId eq categoryId.value) and (CategoryTable.status eq CategoryStatus.ACTIVE) }
            .map(CategoryTable::toModel)
            .singleOrNull()
}
