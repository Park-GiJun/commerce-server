package com.gijun.commerce.catalog.application.port.inbound

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.DeactivateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.RenameCategoryCommand
import com.gijun.commerce.catalog.application.dto.result.CreateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.DeactivateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.RenameCategoryResult

interface CreateCategoryUseCase {
    fun createCategory(command: CreateCategoryCommand): CreateCategoryResult
}

interface RenameCategoryUseCase {
    fun renameCategory(command: RenameCategoryCommand): RenameCategoryResult
}

interface DeactivateCategoryUseCase {
    fun deactivateCategory(command: DeactivateCategoryCommand): DeactivateCategoryResult
}
