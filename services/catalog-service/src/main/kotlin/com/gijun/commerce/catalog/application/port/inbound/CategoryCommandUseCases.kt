package com.gijun.commerce.catalog.application.port.inbound

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.DeactivateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.RenameCategoryCommand
import com.gijun.commerce.catalog.application.dto.result.CreateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.DeactivateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.RenameCategoryResult

interface CreateCategoryUseCase {
    suspend fun createCategory(command: CreateCategoryCommand): CreateCategoryResult
}

interface RenameCategoryUseCase {
    suspend fun renameCategory(command: RenameCategoryCommand): RenameCategoryResult
}

interface DeactivateCategoryUseCase {
    suspend fun deactivateCategory(command: DeactivateCategoryCommand): DeactivateCategoryResult
}
