package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category

import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryCommandPersistencePort
import com.gijun.commerce.catalog.application.port.outbound.persistence.CategoryQueryPersistencePort
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryNameDuplicatedException
import com.gijun.commerce.catalog.domain.category.model.CategoryModel
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.shared.infrastructure.persistence.ConstraintViolations
import org.jetbrains.exposed.v1.core.Sequence
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.nextLongVal
import org.jetbrains.exposed.v1.core.vendors.ForUpdateOption
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.springframework.stereotype.Component

@Component
class CategoryQueryPersistenceAdapter : CategoryQueryPersistencePort {
    override fun findAll(): List<CategoryModel> =
        CategoryTable
            .selectAll()
            .orderBy(CategoryTable.createdAt to SortOrder.ASC, CategoryTable.categoryId to SortOrder.ASC)
            .map(CategoryTable::toModel)

    override fun findAllActive(): List<CategoryModel> =
        CategoryTable
            .selectAll()
            .where { CategoryTable.status eq CategoryStatus.ACTIVE }
            .orderBy(CategoryTable.createdAt to SortOrder.ASC, CategoryTable.categoryId to SortOrder.ASC)
            .map(CategoryTable::toModel)

    override fun findActiveById(categoryId: CategoryId): CategoryModel? =
        CategoryTable
            .selectAll()
            .where { (CategoryTable.categoryId eq categoryId.value) and (CategoryTable.status eq CategoryStatus.ACTIVE) }
            .map(CategoryTable::toModel)
            .singleOrNull()
}

@Component
class CategoryCommandPersistenceAdapter : CategoryCommandPersistencePort {
    override fun nextCategoryId(): CategoryId {
        val next = categoryIdSequence.nextLongVal()
        val number = Table.Dual.select(next).single()[next]
        return CategoryId("C" + number.toString().padStart(MIN_ID_DIGITS, '0'))
    }

    override fun findByIdForShare(categoryId: CategoryId): CategoryModel? =
        CategoryTable
            .selectAll()
            .where { CategoryTable.categoryId eq categoryId.value }
            .forUpdate(ForUpdateOption.PostgreSQL.ForShare())
            .map(CategoryTable::toModel)
            .singleOrNull()

    override fun findByIdForUpdate(categoryId: CategoryId): CategoryModel? =
        CategoryTable
            .selectAll()
            .where { CategoryTable.categoryId eq categoryId.value }
            .forUpdate()
            .map(CategoryTable::toModel)
            .singleOrNull()

    override fun existsActiveChild(categoryId: CategoryId): Boolean =
        CategoryTable
            .select(CategoryTable.categoryId)
            .where { (CategoryTable.parentId eq categoryId.value) and (CategoryTable.status eq CategoryStatus.ACTIVE) }
            .limit(1)
            .toList()
            .isNotEmpty()

    override fun insert(category: CategoryModel) {
        rejectingDuplicatedName(category) { CategoryTable.insert { assign(it, category) } }
    }

    override fun update(category: CategoryModel) {
        rejectingDuplicatedName(category) {
            CategoryTable.update({ CategoryTable.categoryId eq category.categoryId.value }) {
                it[name] = category.name.value
                it[status] = category.status
                it[updatedAt] = category.updatedAt
                it[updatedBy] = category.updatedBy.value
                it[deactivatedAt] = category.deactivatedAt
            }
        }
    }

    private fun rejectingDuplicatedName(
        category: CategoryModel,
        block: () -> Unit,
    ) {
        try {
            block()
        } catch (e: ExposedSQLException) {
            if (ConstraintViolations.nameOf(e) in nameConstraints) throw CategoryNameDuplicatedException(category.name.value, e)
            throw e
        }
    }

    private companion object {
        const val MIN_ID_DIGITS = 4
        val categoryIdSequence = Sequence("category_id_seq")
        val nameConstraints = setOf(CategoryTable.UQ_SIBLING_NAME, CategoryTable.UQ_ROOT_NAME)
    }
}
