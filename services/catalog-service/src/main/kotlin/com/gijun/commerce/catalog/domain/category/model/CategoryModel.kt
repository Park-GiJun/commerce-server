package com.gijun.commerce.catalog.domain.category.model

import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.category.exception.CategoryDepthExceededException
import com.gijun.commerce.catalog.domain.category.exception.CategoryHasActiveChildrenException
import com.gijun.commerce.catalog.domain.category.exception.CategoryInactiveException
import com.gijun.commerce.catalog.domain.category.vo.CategoryName
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.UserId
import java.time.Instant

data class CategoryModel(
    val categoryId: CategoryId,
    val parentId: CategoryId?,
    val depth: Int,
    val name: CategoryName,
    val status: CategoryStatus,
    val createdAt: Instant,
    val createdBy: UserId,
    val updatedAt: Instant,
    val updatedBy: UserId,
    val deactivatedAt: Instant?,
) {
    init {
        require(depth in ROOT_DEPTH..LEAF_DEPTH) { "분류의 깊이는 $ROOT_DEPTH~$LEAF_DEPTH 이다: $depth" }
        require((depth == ROOT_DEPTH) == (parentId == null)) { "대분류만 상위 분류가 없다: $categoryId depth=$depth" }
        require((status == CategoryStatus.INACTIVE) == (deactivatedAt != null)) { "비활성 분류만 비활성 시각이 있다: $categoryId" }
        require(!updatedAt.isBefore(createdAt)) { "고친 시각은 만든 시각보다 이르지 않다: $categoryId" }
    }

    val isActive: Boolean get() = status == CategoryStatus.ACTIVE

    val isLeaf: Boolean get() = depth == LEAF_DEPTH

    fun rename(
        name: CategoryName,
        updatedAt: Instant,
        updatedBy: UserId,
    ): CategoryModel {
        if (!isActive) throw CategoryInactiveException(categoryId.value)
        if (name == this.name) return this
        return copy(name = name, updatedAt = updatedAt, updatedBy = updatedBy)
    }

    fun deactivate(
        hasActiveChildren: Boolean,
        deactivatedAt: Instant,
        deactivatedBy: UserId,
    ): CategoryModel {
        if (!isActive) return this
        if (hasActiveChildren) throw CategoryHasActiveChildrenException(categoryId.value)
        return copy(
            status = CategoryStatus.INACTIVE,
            updatedAt = deactivatedAt,
            updatedBy = deactivatedBy,
            deactivatedAt = deactivatedAt,
        )
    }

    companion object {
        const val ROOT_DEPTH = 1
        const val LEAF_DEPTH = 3

        fun create(
            categoryId: CategoryId,
            parent: CategoryModel?,
            name: CategoryName,
            createdAt: Instant,
            createdBy: UserId,
        ): CategoryModel {
            if (parent != null) {
                if (!parent.isActive) throw CategoryInactiveException(parent.categoryId.value)
                if (parent.isLeaf) throw CategoryDepthExceededException(parent.categoryId.value)
            }
            return CategoryModel(
                categoryId = categoryId,
                parentId = parent?.categoryId,
                depth = parent?.depth?.plus(1) ?: ROOT_DEPTH,
                name = name,
                status = CategoryStatus.ACTIVE,
                createdAt = createdAt,
                createdBy = createdBy,
                updatedAt = createdAt,
                updatedBy = createdBy,
                deactivatedAt = null,
            )
        }
    }
}
