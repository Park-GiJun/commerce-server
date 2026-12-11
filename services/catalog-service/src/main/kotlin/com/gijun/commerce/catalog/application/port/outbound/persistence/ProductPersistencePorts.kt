package com.gijun.commerce.catalog.application.port.outbound.persistence

import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ProductId

data class PublishedProductCriteria(
    val categoryId: CategoryId?,
    val keyword: SearchKeyword?,
    val sort: ProductSort,
    val cursor: ProductCursor?,
    val limit: Int,
)

interface ProductQueryPersistencePort {
    suspend fun findPublishedById(productId: ProductId): ProductModel?

    suspend fun findPublished(criteria: PublishedProductCriteria): List<ProductModel>
}

interface ProductCommandPersistencePort {
    suspend fun nextProductId(): ProductId

    suspend fun insert(product: ProductModel)
}
