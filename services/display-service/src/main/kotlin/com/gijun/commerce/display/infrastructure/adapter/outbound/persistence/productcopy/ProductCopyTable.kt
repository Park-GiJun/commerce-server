package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy

import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object ProductCopyTable : Table("product_copy") {
    val productId = varchar("product_id", 10)
    val categoryId = varchar("category_id", 10).nullable()
    val name = varchar("name", 100)
    val price = long("price")
    val imageUrl = varchar("image_url", 2048).nullable()
    val publishedAt = instant("published_at")

    override val primaryKey = PrimaryKey(productId)
}
