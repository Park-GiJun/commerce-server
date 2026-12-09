package com.gijun.commerce.catalog.application.port.inbound

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.result.CreateCategoryResult

interface CreateCategoryUseCase {
    suspend fun createCategory(command: CreateCategoryCommand): CreateCategoryResult
}
