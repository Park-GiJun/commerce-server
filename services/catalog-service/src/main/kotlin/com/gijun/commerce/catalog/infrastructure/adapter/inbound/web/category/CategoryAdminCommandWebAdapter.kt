package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category

import com.gijun.commerce.catalog.application.port.inbound.CreateCategoryUseCase
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.CreateCategoryRequest
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.CreateCategoryResponse
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/categories", version = "1")
class CategoryAdminCommandWebAdapter(
    private val createCategoryUseCase: CreateCategoryUseCase,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    suspend fun createCategory(
        @RequestBody request: CreateCategoryRequest,
    ): ApiResponse<CreateCategoryResponse> =
        ApiResponse.ok(CreateCategoryResponse.from(createCategoryUseCase.createCategory(request.toCommand())))
}
