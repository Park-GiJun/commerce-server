package com.gijun.commerce.catalog.application.port.outbound.persistence

import com.gijun.commerce.catalog.application.dto.condition.AdminProductListCondition
import com.gijun.commerce.catalog.application.dto.condition.PublishedProductScanCondition
import com.gijun.commerce.catalog.application.dto.condition.PublishedProductSearchCondition
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.contracts.vo.ProductId

interface ProductQueryPersistencePort {
    suspend fun findPublishedById(productId: ProductId): ProductModel?

    suspend fun findPublished(condition: PublishedProductSearchCondition): List<ProductModel>

    suspend fun findAll(condition: AdminProductListCondition): List<ProductModel>

    suspend fun findPublishedInOrder(condition: PublishedProductScanCondition): List<ProductModel>
}

interface ProductCommandPersistencePort {
    suspend fun nextProductId(): ProductId

    suspend fun findByIdForUpdate(productId: ProductId): ProductModel?

    suspend fun insert(product: ProductModel)

    suspend fun markPublished(product: ProductModel): Boolean
}
