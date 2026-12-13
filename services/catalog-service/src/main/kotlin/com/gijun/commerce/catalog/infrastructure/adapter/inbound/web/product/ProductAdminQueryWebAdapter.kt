package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.port.inbound.ListAdminProductsUseCase
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.AdminProductListRequest
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.AdminProductPageResponse
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/products", version = "1")
class ProductAdminQueryWebAdapter(
    private val listAdminProductsUseCase: ListAdminProductsUseCase,
) {
    @GetMapping
    suspend fun listAdminProducts(
        @RequestParam(required = false) status: String?,
        @RequestParam(required = false) size: String?,
        @RequestParam(required = false) cursor: String?,
    ): ApiResponse<AdminProductPageResponse> {
        val query = AdminProductListRequest(status, size, cursor).toQuery()
        return ApiResponse.ok(AdminProductPageResponse.from(listAdminProductsUseCase.listAdminProducts(query)))
    }
}
