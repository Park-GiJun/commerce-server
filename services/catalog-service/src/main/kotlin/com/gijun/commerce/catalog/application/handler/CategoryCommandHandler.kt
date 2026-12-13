package com.gijun.commerce.catalog.application.handler

import com.gijun.commerce.catalog.application.dto.command.CreateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.DeactivateCategoryCommand
import com.gijun.commerce.catalog.application.dto.command.RenameCategoryCommand
import com.gijun.commerce.catalog.application.dto.result.CreateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.DeactivateCategoryResult
import com.gijun.commerce.catalog.application.dto.result.RenameCategoryResult
import com.gijun.commerce.catalog.application.port.inbound.CreateCategoryUseCase
import com.gijun.commerce.catalog.application.port.inbound.DeactivateCategoryUseCase
import com.gijun.commerce.catalog.application.port.inbound.RenameCategoryUseCase
import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryCommandPersistencePort
import com.gijun.commerce.catalog.domain.category.exception.CategoryNotFoundException
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import java.time.Clock
import org.springframework.stereotype.Service

@Service
class CategoryCommandHandler(
    private val transactions: TransactionPort,
    private val categories: CategoryCommandPersistencePort,
    private val clock: Clock,
) : CreateCategoryUseCase,
    RenameCategoryUseCase,
    DeactivateCategoryUseCase {
    override suspend fun createCategory(command: CreateCategoryCommand): CreateCategoryResult =
        transactions.write {
            val parent =
                command.parentId?.let { categories.findByIdForShare(it) ?: throw CategoryNotFoundException(it.value) }
            val category =
                CategoryModel.create(
                    categoryId = categories.nextCategoryId(),
                    parent = parent,
                    name = command.name,
                    createdAt = clock.instant(),
                    createdBy = command.actorId,
                )
            categories.insert(category)
            CreateCategoryResult.from(category)
        }

    override suspend fun renameCategory(command: RenameCategoryCommand): RenameCategoryResult =
        transactions.write {
            val category =
                categories.findByIdForUpdate(command.categoryId) ?: throw CategoryNotFoundException(command.categoryId.value)
            val renamed = category.rename(name = command.newName, updatedAt = clock.instant(), updatedBy = command.actorId)
            categories.update(renamed)
            RenameCategoryResult.from(renamed)
        }

    override suspend fun deactivateCategory(command: DeactivateCategoryCommand): DeactivateCategoryResult =
        transactions.write {
            val category =
                categories.findByIdForUpdate(command.categoryId) ?: throw CategoryNotFoundException(command.categoryId.value)
            val deactivated =
                category.deactivate(
                    hasActiveChildren = categories.existsActiveChild(command.categoryId),
                    deactivatedAt = clock.instant(),
                    deactivatedBy = command.actorId,
                )
            categories.update(deactivated)
            DeactivateCategoryResult.from(deactivated)
        }
}
