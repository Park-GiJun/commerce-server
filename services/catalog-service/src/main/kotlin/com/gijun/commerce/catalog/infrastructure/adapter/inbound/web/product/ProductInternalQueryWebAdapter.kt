package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.port.inbound.ListInternalProductsUseCase
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.InternalProductListRequest
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.InternalProductPageResponse
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/internal/products", version = "1")
class ProductInternalQueryWebAdapter(
    private val listInternalProductsUseCase: ListInternalProductsUseCase,
) {
    @GetMapping
    suspend fun listInternalProducts(
        @RequestParam(required = false) size: String?,
        @RequestParam(required = false) cursor: String?,
    ): ApiResponse<InternalProductPageResponse> {
        val query = InternalProductListRequest(size, cursor).toQuery()
        return ApiResponse.ok(InternalProductPageResponse.from(listInternalProductsUseCase.listInternalProducts(query)))
    }
}
