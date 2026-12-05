package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product

import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object ProductTable : Table("product") {
    val productId = varchar("product_id", 10)
    val categoryId = varchar("category_id", 10)
    val categoryDepth = short("category_depth")
    val name = varchar("name", 100)
    val description = text("description")
    val price = long("price")
    val status = enumerationByName<ProductStatus>("status", 16)
    val createdAt = instant("created_at")
    val publishedAt = instant("published_at").nullable()

    override val primaryKey = PrimaryKey(productId)
}
