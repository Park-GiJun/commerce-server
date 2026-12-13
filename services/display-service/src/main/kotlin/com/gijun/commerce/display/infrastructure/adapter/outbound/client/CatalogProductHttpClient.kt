package com.gijun.commerce.display.infrastructure.adapter.outbound.client

import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.service.annotation.GetExchange
import org.springframework.web.service.annotation.HttpExchange

@HttpExchange("/internal/products")
interface CatalogProductHttpClient {
    @GetExchange
    suspend fun listProducts(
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
