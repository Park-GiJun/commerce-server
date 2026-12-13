package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object CategoryTable : Table("category") {
    val categoryId = varchar("category_id", 10)
    val parentId = varchar("parent_id", 10).nullable()
    val parentDepth = short("parent_depth").nullable()
    val depth = short("depth")
    val name = varchar("name", 50)
    val status = enumerationByName<CategoryStatus>("status", 16)
    val createdAt = instant("created_at")
    val createdBy = varchar("created_by", 36)
    val updatedAt = instant("updated_at")
    val updatedBy = varchar("updated_by", 36)
    val deactivatedAt = instant("deactivated_at").nullable()

    override val primaryKey = PrimaryKey(categoryId)

    const val UQ_SIBLING_NAME = "uq_category_sibling_name"
    const val UQ_ROOT_NAME = "uq_category_root_name"

    fun toModel(row: ResultRow): CategoryModel =
        CategoryModel(
            categoryId = CategoryId(row[categoryId]),
            parentId = row[parentId]?.let(::CategoryId),
            depth = row[depth].toInt(),
            name = CategoryName(row[name]),
            status = row[status],
            createdAt = row[createdAt],
            createdBy = UserId(row[createdBy]),
            updatedAt = row[updatedAt],
            updatedBy = UserId(row[updatedBy]),
            deactivatedAt = row[deactivatedAt],
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: CategoryModel,
    ) {
        statement[categoryId] = model.categoryId.value
        statement[parentId] = model.parentId?.value
        statement[parentDepth] = model.parentId?.let { (model.depth - 1).toShort() }
        statement[depth] = model.depth.toShort()
        statement[name] = model.name.value
        statement[status] = model.status
        statement[createdAt] = model.createdAt
        statement[createdBy] = model.createdBy.value
        statement[updatedAt] = model.updatedAt
        statement[updatedBy] = model.updatedBy.value
        statement[deactivatedAt] = model.deactivatedAt
    }
}
