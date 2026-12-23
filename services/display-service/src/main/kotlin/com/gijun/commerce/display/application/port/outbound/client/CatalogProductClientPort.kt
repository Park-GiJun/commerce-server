package com.gijun.commerce.display.application.port.outbound.client

import com.gijun.commerce.display.application.dto.result.CatalogProductPageResult

interface CatalogProductClientPort {
    fun fetchPublishedProducts(
        size: Int,
        cursor: String?,
    ): CatalogProductPageResult
}
