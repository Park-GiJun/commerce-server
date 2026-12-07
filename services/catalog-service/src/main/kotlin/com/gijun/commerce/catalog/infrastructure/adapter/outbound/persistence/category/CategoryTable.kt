package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table

object CategoryTable : Table("category") {
    val categoryId = varchar("category_id", 10)
    val parentId = varchar("parent_id", 10).nullable()
    val parentDepth = short("parent_depth").nullable()
    val depth = short("depth")
    val name = varchar("name", 50)
    val status = enumerationByName<CategoryStatus>("status", 16)
    val createdAt = instant("created_at")
    val deactivatedAt = instant("deactivated_at").nullable()

    override val primaryKey = PrimaryKey(categoryId)

    fun toModel(row: ResultRow): CategoryModel =
        CategoryModel(
            categoryId = CategoryId(row[categoryId]),
            parentId = row[parentId]?.let(::CategoryId),
            depth = row[depth].toInt(),
            name = CategoryName(row[name]),
            status = row[status],
            createdAt = row[createdAt],
            deactivatedAt = row[deactivatedAt],
        )
}
