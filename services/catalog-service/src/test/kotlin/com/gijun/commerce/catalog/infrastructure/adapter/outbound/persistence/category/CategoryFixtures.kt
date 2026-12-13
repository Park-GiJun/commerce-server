package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.shared.testing.TestDatabase
import java.time.Instant
import org.jetbrains.exposed.v1.core.statements.InsertStatement
import org.jetbrains.exposed.v1.r2dbc.insert

object CategoryFixtures {
    val CREATED_AT: Instant = Instant.parse("2026-12-04T00:00:00Z")
    const val TOP = "C0001"
    const val MIDDLE = "C0002"
    const val LEAF = "C0003"
    const val CREATED_BY = "11111111-1111-4111-8111-111111111111"

    fun CategoryTable.active(
        statement: InsertStatement<*>,
        categoryId: String,
        depth: Short,
        parentId: String?,
        name: String,
        parentDepth: Short? = parentId?.let { (depth - 1).toShort() },
        createdAt: Instant = CREATED_AT,
    ) {
        statement[this.categoryId] = categoryId
        statement[this.parentId] = parentId
        statement[this.parentDepth] = parentDepth
        statement[this.depth] = depth
        statement[this.name] = name
        statement[status] = CategoryStatus.ACTIVE
        statement[this.createdAt] = createdAt
        statement[createdBy] = CREATED_BY
        statement[updatedAt] = createdAt
        statement[updatedBy] = CREATED_BY
    }

    suspend fun TestDatabase.seedTree() {
        transactions.write {
            CategoryTable.insert { active(it, TOP, 1, null, "주방") }
            CategoryTable.insert { active(it, MIDDLE, 2, TOP, "식기") }
            CategoryTable.insert { active(it, LEAF, 3, MIDDLE, "머그컵") }
        }
    }
}
