package com.gijun.commerce.catalog.application.port.inbound

import com.gijun.commerce.catalog.application.dto.query.GetProductQuery
import com.gijun.commerce.catalog.application.dto.query.ListAdminProductsQuery
import com.gijun.commerce.catalog.application.dto.query.ListInternalProductsQuery
import com.gijun.commerce.catalog.application.dto.query.SearchProductsQuery
import com.gijun.commerce.catalog.application.dto.result.AdminProductPageResult
import com.gijun.commerce.catalog.application.dto.result.InternalProductPageResult
import com.gijun.commerce.catalog.application.dto.result.ProductPageResult
import com.gijun.commerce.catalog.application.dto.result.ProductResult

interface SearchProductsUseCase {
    suspend fun searchProducts(query: SearchProductsQuery): ProductPageResult
}

interface GetProductUseCase {
    suspend fun getProduct(query: GetProductQuery): ProductResult
}

interface ListAdminProductsUseCase {
    suspend fun listAdminProducts(query: ListAdminProductsQuery): AdminProductPageResult
}

interface ListInternalProductsUseCase {
    suspend fun listInternalProducts(query: ListInternalProductsQuery): InternalProductPageResult
}
