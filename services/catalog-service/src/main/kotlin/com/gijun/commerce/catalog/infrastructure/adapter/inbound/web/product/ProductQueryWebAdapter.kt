package com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product

import com.gijun.commerce.catalog.application.port.inbound.GetProductUseCase
import com.gijun.commerce.catalog.application.port.inbound.SearchProductsUseCase
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.ProductDetailResponse
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.ProductPageResponse
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.ProductRequest
import com.gijun.commerce.catalog.infrastructure.adapter.inbound.web.product.dto.ProductSearchRequest
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/products", version = "1")
class ProductQueryWebAdapter(
    private val searchProductsUseCase: SearchProductsUseCase,
    private val getProductUseCase: GetProductUseCase,
) {
    @GetMapping
    suspend fun searchProducts(
        @RequestParam(required = false) categoryId: String?,
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) sort: String?,
        @RequestParam(required = false) size: String?,
        @RequestParam(required = false) cursor: String?,
    ): ApiResponse<ProductPageResponse> {
        val query = ProductSearchRequest(categoryId, q, sort, size, cursor).toQuery()
        return ApiResponse.ok(ProductPageResponse.from(searchProductsUseCase.searchProducts(query)))
    }

    @GetMapping("/{productId}")
    suspend fun getProduct(
        @PathVariable productId: String,
    ): ApiResponse<ProductDetailResponse> {
        val query = ProductRequest(productId).toQuery()
        return ApiResponse.ok(ProductDetailResponse.from(getProductUseCase.getProduct(query)))
    }
}
