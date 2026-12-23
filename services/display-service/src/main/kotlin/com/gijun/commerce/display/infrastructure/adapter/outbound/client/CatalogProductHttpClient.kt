package com.gijun.commerce.display.infrastructure.adapter.outbound.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam

@FeignClient(name = "catalog-service", path = "/internal/products")
interface CatalogProductHttpClient {
    @GetMapping
    fun listProducts(
        @RequestParam size: Int,
        @RequestParam(required = false) cursor: String?,
    ): CatalogProductPageEnvelope
}

data class CatalogProductPageEnvelope(
    val data: CatalogProductPageResponse? = null,
)

data class CatalogProductPageResponse(
    val items: List<CatalogProductResponse>? = null,
    val nextCursor: String? = null,
)

data class CatalogProductResponse(
    val productId: String? = null,
    val categoryId: String? = null,
    val name: String? = null,
    val price: Long? = null,
    val imageUrl: String? = null,
    val publishedAt: String? = null,
)
