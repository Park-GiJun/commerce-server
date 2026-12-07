package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.result.CategoryNodeResult
import com.gijun.commerce.catalog.application.port.inbound.GetCategoryTreeUseCase
import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryQueryPersistencePort
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import org.springframework.stereotype.Service

@Service
class CategoryQueryHandler(
    private val transactions: TransactionPort,
    private val categories: CategoryQueryPersistencePort,
) : GetCategoryTreeUseCase {
    override suspend fun getCategoryTree(): List<CategoryNodeResult> =
        CategoryNodeResult.forestOf(transactions.query { categories.findAllActive() })
}
