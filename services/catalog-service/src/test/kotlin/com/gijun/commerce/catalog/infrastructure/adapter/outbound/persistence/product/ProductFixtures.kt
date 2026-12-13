package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product

import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryFixtures
import com.gijun.commerce.shared.testing.TestDatabase
import java.time.Instant
import org.jetbrains.exposed.v1.r2dbc.insert

object ProductFixtures {
    val CREATED_AT: Instant = CategoryFixtures.CREATED_AT.plusSeconds(60)
    val PUBLISHED_AT: Instant = Instant.parse("2026-12-05T00:00:00Z")

    suspend fun TestDatabase.insertProduct(
        productId: String,
        name: String = "상품 $productId",
        price: Long = 10_000,
        categoryId: String = CategoryFixtures.LEAF,
        publishedAt: Instant? = PUBLISHED_AT,
        imageUrl: String? = null,
        description: String = "설명 $productId",
        createdAt: Instant = CREATED_AT,
    ) {
        transactions.write {
            ProductTable.insert {
                it[ProductTable.productId] = productId
                it[ProductTable.categoryId] = categoryId
                it[categoryDepth] = 3
                it[ProductTable.name] = name
                it[ProductTable.description] = description
                it[ProductTable.price] = price
                it[ProductTable.imageUrl] = imageUrl
                it[status] = if (publishedAt == null) ProductStatus.DRAFT else ProductStatus.PUBLISHED
                it[ProductTable.createdAt] = createdAt
                it[createdBy] = CategoryFixtures.CREATED_BY
                it[updatedAt] = publishedAt ?: createdAt
                it[updatedBy] = CategoryFixtures.CREATED_BY
                it[ProductTable.publishedAt] = publishedAt
            }
        }
    }
}
