package com.gijun.commerce.catalog.application.port.inbound

import com.gijun.commerce.catalog.application.dto.query.GetProductQuery
import com.gijun.commerce.catalog.application.dto.query.SearchProductsQuery
import com.gijun.commerce.catalog.application.dto.result.ProductPageResult
import com.gijun.commerce.catalog.application.dto.result.ProductResult

interface SearchProductsUseCase {
    suspend fun searchProducts(query: SearchProductsQuery): ProductPageResult
}

interface GetProductUseCase {
    suspend fun getProduct(query: GetProductQuery): ProductResult
}
