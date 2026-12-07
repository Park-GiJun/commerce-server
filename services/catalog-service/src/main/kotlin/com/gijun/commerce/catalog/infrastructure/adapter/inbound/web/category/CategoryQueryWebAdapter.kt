package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category

import com.gijun.commerce.catalog.application.port.inbound.GetCategoryTreeUseCase
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.CategoryNodeResponse
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/categories", version = "1")
class CategoryQueryWebAdapter(
    private val getCategoryTreeUseCase: GetCategoryTreeUseCase,
) {
    @GetMapping
    suspend fun getCategoryTree(): ApiResponse<List<CategoryNodeResponse>> =
        ApiResponse.ok(getCategoryTreeUseCase.getCategoryTree().map(CategoryNodeResponse::from))
}
