package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product

import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.ProductDescription
import com.gijun.commerce.catalog.domain.product.vo.ProductName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.Money
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object ProductTable : Table("product") {
    val productId = varchar("product_id", 10)
    val categoryId = varchar("category_id", 10)
    val categoryDepth = short("category_depth")
    val name = varchar("name", 100)
    val description = text("description")
    val price = long("price")
    val imageUrl = varchar("image_url", 2048).nullable()
    val status = enumerationByName<ProductStatus>("status", 16)
    val createdAt = instant("created_at")
    val createdBy = varchar("created_by", 36)
    val updatedAt = instant("updated_at")
    val updatedBy = varchar("updated_by", 36)
    val publishedAt = instant("published_at").nullable()

    override val primaryKey = PrimaryKey(productId)

    fun toModel(row: ResultRow): ProductModel =
        ProductModel(
            productId = ProductId(row[productId]),
            categoryId = CategoryId(row[categoryId]),
            name = ProductName(row[name]),
            description = ProductDescription(row[description]),
            price = Money(row[price]),
            imageUrl = row[imageUrl]?.let(::ImageUrl),
            status = row[status],
            createdAt = row[createdAt],
            createdBy = UserId(row[createdBy]),
            updatedAt = row[updatedAt],
            updatedBy = UserId(row[updatedBy]),
            publishedAt = row[publishedAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: ProductModel,
    ) {
        statement[productId] = model.productId.value
        statement[categoryId] = model.categoryId.value
        statement[categoryDepth] = CategoryModel.LEAF_DEPTH.toShort()
        statement[name] = model.name.value
        statement[description] = model.description.value
        statement[price] = model.price.value
        statement[imageUrl] = model.imageUrl?.value
        statement[status] = model.status
        statement[createdAt] = model.createdAt
        statement[createdBy] = model.createdBy.value
        statement[updatedAt] = model.updatedAt
        statement[updatedBy] = model.updatedBy.value
        statement[publishedAt] = model.publishedAt
    }
}
