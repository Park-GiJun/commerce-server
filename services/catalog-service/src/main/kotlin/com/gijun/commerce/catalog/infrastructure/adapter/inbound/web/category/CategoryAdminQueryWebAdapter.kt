package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category

import com.gijun.commerce.catalog.application.port.inbound.GetAdminCategoryTreeUseCase
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.category.dto.AdminCategoryNodeResponse
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/categories", version = "1")
class CategoryAdminQueryWebAdapter(
    private val getAdminCategoryTreeUseCase: GetAdminCategoryTreeUseCase,
) {
    @GetMapping
    suspend fun getAdminCategoryTree(): ApiResponse<List<AdminCategoryNodeResponse>> =
        ApiResponse.ok(getAdminCategoryTreeUseCase.getAdminCategoryTree().map(AdminCategoryNodeResponse::from))
}
