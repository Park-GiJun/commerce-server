package com.gijun.commerce.catalog.application.port.inbound

import com.gijun.commerce.catalog.application.dto.result.AdminCategoryNodeResult
import com.gijun.commerce.catalog.application.dto.result.CategoryNodeResult

interface GetCategoryTreeUseCase {
    fun getCategoryTree(): List<CategoryNodeResult>
}

interface GetAdminCategoryTreeUseCase {
    fun getAdminCategoryTree(): List<AdminCategoryNodeResult>
}
