package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy

import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object ProductCopyTable : Table("product_copy") {
    val productId = varchar("product_id", 10)
    val categoryId = varchar("category_id", 10).nullable()
    val name = varchar("name", 100)
    val price = long("price")
    val imageUrl = varchar("image_url", 2048).nullable()
    val publishedAt = instant("published_at")

    override val primaryKey = PrimaryKey(productId)

    fun toModel(row: ResultRow): ProductCopyModel =
        ProductCopyModel(
            productId = ProductId(row[productId]),
            categoryId = row[categoryId]?.let(::CategoryId),
            name = row[name],
            price = Money(row[price]),
            imageUrl = row[imageUrl]?.let(::ImageUrl),
            publishedAt = row[publishedAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: ProductCopyModel,
    ) {
        statement[productId] = model.productId.value
        statement[categoryId] = model.categoryId?.value
        statement[name] = model.name
        statement[price] = model.price.value
        statement[imageUrl] = model.imageUrl?.value
        statement[publishedAt] = model.publishedAt
    }
}
