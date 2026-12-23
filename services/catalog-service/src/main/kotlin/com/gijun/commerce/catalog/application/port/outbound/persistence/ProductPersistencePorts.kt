package com.gijun.commerce.catalog.application.port.outbound.persistence

import com.gijun.commerce.catalog.application.dto.condition.AdminProductListCondition
import com.gijun.commerce.catalog.application.dto.condition.PublishedProductScanCondition
import com.gijun.commerce.catalog.application.dto.condition.PublishedProductSearchCondition
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.contracts.vo.ProductId

interface ProductQueryPersistencePort {
    fun findPublishedById(productId: ProductId): ProductModel?

    fun findPublished(condition: PublishedProductSearchCondition): List<ProductModel>

    fun findAll(condition: AdminProductListCondition): List<ProductModel>

    fun findPublishedInOrder(condition: PublishedProductScanCondition): List<ProductModel>
}

interface ProductCommandPersistencePort {
    fun nextProductId(): ProductId

    fun findByIdForUpdate(productId: ProductId): ProductModel?

    fun insert(product: ProductModel)

    fun markPublished(product: ProductModel): Boolean
}
