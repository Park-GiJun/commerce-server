package com.gijun.commerce.catalog.application.port.outbound.persistence

import com.gijun.commerce.catalog.application.dto.condition.PublishedProductSearchCondition
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.contracts.vo.ProductId

interface ProductQueryPersistencePort {
    suspend fun findPublishedById(productId: ProductId): ProductModel?

    suspend fun findPublished(condition: PublishedProductSearchCondition): List<ProductModel>
}

interface ProductCommandPersistencePort {
    suspend fun nextProductId(): ProductId

    suspend fun insert(product: ProductModel)
}
