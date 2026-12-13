package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category

import com.gijun.commerce.catalog.application.dto.command.DeactivateCategoryCommand
import com.gijun.commerce.catalog.application.port.inbound.CreateCategoryUseCase
import com.gijun.commerce.catalog.application.port.inbound.DeactivateCategoryUseCase
import com.gijun.commerce.catalog.application.port.inbound.RenameCategoryUseCase
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.CreateCategoryRequest
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.CreateCategoryResponse
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.DeactivateCategoryResponse
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.RenameCategoryRequest
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.RenameCategoryResponse
import com.gijun.commerce.catalog.shared.web.common.USER_ID_HEADER
import com.gijun.commerce.catalog.shared.web.common.actorId
import com.gijun.commerce.catalog.shared.web.common.requestValue
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/categories", version = "1")
class CategoryAdminCommandWebAdapter(
    private val createCategoryUseCase: CreateCategoryUseCase,
    private val renameCategoryUseCase: RenameCategoryUseCase,
    private val deactivateCategoryUseCase: DeactivateCategoryUseCase,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    suspend fun createCategory(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @RequestBody request: CreateCategoryRequest,
    ): ApiResponse<CreateCategoryResponse> =
        ApiResponse.ok(CreateCategoryResponse.from(createCategoryUseCase.createCategory(request.toCommand(actorId(userId)))))

    @PatchMapping("/{categoryId}")
    suspend fun renameCategory(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @PathVariable categoryId: String,
        @RequestBody request: RenameCategoryRequest,
    ): ApiResponse<RenameCategoryResponse> {
        val command = request.toCommand(categoryId, actorId(userId))
        return ApiResponse.ok(RenameCategoryResponse.from(renameCategoryUseCase.renameCategory(command)))
    }

    @PostMapping("/{categoryId}/deactivate")
    suspend fun deactivateCategory(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @PathVariable categoryId: String,
    ): ApiResponse<DeactivateCategoryResponse> {
        val command = DeactivateCategoryCommand(requestValue("categoryId") { CategoryId(categoryId) }, actorId(userId))
        return ApiResponse.ok(DeactivateCategoryResponse.from(deactivateCategoryUseCase.deactivateCategory(command)))
    }
}
