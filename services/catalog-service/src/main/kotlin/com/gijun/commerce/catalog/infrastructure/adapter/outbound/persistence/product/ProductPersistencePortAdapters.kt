package com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.product

import com.gijun.commerce.catalog.application.dto.condition.AdminProductListCondition
import com.gijun.commerce.catalog.application.dto.condition.PublishedProductScanCondition
import com.gijun.commerce.catalog.application.dto.condition.PublishedProductSearchCondition
import com.gijun.commerce.catalog.application.port.outbound.persistence.ProductCommandPersistencePort
import com.gijun.commerce.catalog.application.port.outbound.persistence.ProductQueryPersistencePort
import com.gijun.commerce.catalog.domain.category.enums.CategoryStatus
import com.gijun.commerce.catalog.domain.product.enums.ProductSort
import com.gijun.commerce.catalog.domain.product.enums.ProductStatus
import com.gijun.commerce.catalog.domain.product.model.ProductModel
import com.gijun.commerce.catalog.domain.product.vo.AdminProductCursor
import com.gijun.commerce.catalog.domain.product.vo.ProductCursor
import com.gijun.commerce.catalog.domain.product.vo.PublishedProductCursor
import com.gijun.commerce.catalog.domain.product.vo.SearchKeyword
import com.gijun.commerce.catalog.infrastructure.adapter.outbound.persistence.category.CategoryTable
import com.gijun.commerce.contracts.vo.CategoryId
import com.gijun.commerce.contracts.vo.ProductId
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.ColumnSet
import org.jetbrains.exposed.v1.core.ComparisonOp
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.Sequence
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.nextLongVal
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.core.stringParam
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.select
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update
import org.springframework.stereotype.Component

private class ILikeOp(
    expression: Expression<*>,
    pattern: Expression<*>,
) : ComparisonOp(expression, pattern, "ILIKE")

@Component
class ProductQueryPersistenceAdapter : ProductQueryPersistencePort {
    override suspend fun findPublishedById(productId: ProductId): ProductModel? =
        ProductTable
            .selectAll()
            .where { (ProductTable.productId eq productId.value) and published() }
            .map(ProductTable::toModel)
            .singleOrNull()

    override suspend fun findPublished(condition: PublishedProductSearchCondition): List<ProductModel> {
        val conditions =
            listOfNotNull(
                published(),
                condition.categoryId?.let(::underCategory),
                condition.keyword?.let(::nameContains),
                condition.cursor?.let(::after),
            )
        return sourceOf(condition.categoryId)
            .select(ProductTable.columns)
            .where { conditions.reduce { all, condition -> all and condition } }
            .orderBy(*orderOf(condition.sort))
            .limit(condition.limit)
            .map(ProductTable::toModel)
            .toList()
    }

    override suspend fun findAll(condition: AdminProductListCondition): List<ProductModel> {
        val conditions =
            listOfNotNull(
                condition.status?.let { ProductTable.status eq it },
                condition.cursor?.let(::afterCreated),
            )
        return ProductTable
            .selectAll()
            .apply { if (conditions.isNotEmpty()) where { conditions.reduce { all, condition -> all and condition } } }
            .orderBy(ProductTable.createdAt to SortOrder.DESC, ProductTable.productId to SortOrder.DESC)
            .limit(condition.limit)
            .map(ProductTable::toModel)
            .toList()
    }

    override suspend fun findPublishedInOrder(condition: PublishedProductScanCondition): List<ProductModel> {
        val conditions = listOfNotNull(published(), condition.cursor?.let(::afterPublished))
        return ProductTable
            .selectAll()
            .where { conditions.reduce { all, condition -> all and condition } }
            .orderBy(ProductTable.publishedAt to SortOrder.ASC, ProductTable.productId to SortOrder.ASC)
            .limit(condition.limit)
            .map(ProductTable::toModel)
            .toList()
    }

    private fun afterPublished(cursor: PublishedProductCursor): Op<Boolean> =
        (ProductTable.publishedAt greater cursor.publishedAt) or
            ((ProductTable.publishedAt eq cursor.publishedAt) and (ProductTable.productId greater cursor.productId.value))

    private fun afterCreated(cursor: AdminProductCursor): Op<Boolean> =
        (ProductTable.createdAt less cursor.createdAt) or
            ((ProductTable.createdAt eq cursor.createdAt) and (ProductTable.productId less cursor.productId.value))

    private fun published(): Op<Boolean> = ProductTable.status eq ProductStatus.PUBLISHED

    private fun sourceOf(categoryId: CategoryId?): ColumnSet =
        if (categoryId == null) {
            ProductTable
        } else {
            ProductTable
                .join(LEAF, JoinType.INNER, ProductTable.categoryId, LEAF[CategoryTable.categoryId])
                .join(MIDDLE, JoinType.INNER, LEAF[CategoryTable.parentId], MIDDLE[CategoryTable.categoryId])
        }

    private fun underCategory(categoryId: CategoryId): Op<Boolean> =
        (LEAF[CategoryTable.status] eq CategoryStatus.ACTIVE) and
            (
                (LEAF[CategoryTable.categoryId] eq categoryId.value) or
                    (LEAF[CategoryTable.parentId] eq categoryId.value) or
                    (MIDDLE[CategoryTable.parentId] eq categoryId.value)
            )

    private fun nameContains(keyword: SearchKeyword): Op<Boolean> =
        ILikeOp(ProductTable.name, stringParam(WILDCARD + escapeLike(keyword.value) + WILDCARD))

    private fun after(cursor: ProductCursor): Op<Boolean> {
        val productId = cursor.productId.value
        return when (cursor) {
            is ProductCursor.Latest -> {
                (ProductTable.publishedAt less cursor.publishedAt) or
                    ((ProductTable.publishedAt eq cursor.publishedAt) and (ProductTable.productId less productId))
            }

            is ProductCursor.Price -> {
                val price = cursor.price.value
                val beyond =
                    if (cursor.sort == ProductSort.PRICE_ASC) ProductTable.price greater price else ProductTable.price less price
                beyond or ((ProductTable.price eq price) and (ProductTable.productId greater productId))
            }
        }
    }

    private fun orderOf(sort: ProductSort): Array<Pair<Expression<*>, SortOrder>> =
        when (sort) {
            ProductSort.LATEST -> arrayOf(ProductTable.publishedAt to SortOrder.DESC, ProductTable.productId to SortOrder.DESC)
            ProductSort.PRICE_ASC -> arrayOf(ProductTable.price to SortOrder.ASC, ProductTable.productId to SortOrder.ASC)
            ProductSort.PRICE_DESC -> arrayOf(ProductTable.price to SortOrder.DESC, ProductTable.productId to SortOrder.ASC)
        }

    private companion object {
        const val WILDCARD = "%"
        val LEAF = CategoryTable.alias("leaf")
        val MIDDLE = CategoryTable.alias("middle")
        val LIKE_SPECIALS = Regex("""[\\%_]""")

        fun escapeLike(value: String): String = LIKE_SPECIALS.replace(value) { """\""" + it.value }
    }
}

@Component
class ProductCommandPersistenceAdapter : ProductCommandPersistencePort {
    override suspend fun nextProductId(): ProductId {
        val next = productIdSequence.nextLongVal()
        val number = Table.Dual.select(next).single()[next]
        return ProductId("P" + number.toString().padStart(MIN_ID_DIGITS, '0'))
    }

    override suspend fun findByIdForUpdate(productId: ProductId): ProductModel? =
        ProductTable
            .selectAll()
            .where { ProductTable.productId eq productId.value }
            .forUpdate()
            .map(ProductTable::toModel)
            .singleOrNull()

    override suspend fun insert(product: ProductModel) {
        ProductTable.insert { assign(it, product) }
    }

    override suspend fun markPublished(product: ProductModel): Boolean =
        ProductTable.update({ (ProductTable.productId eq product.productId.value) and (ProductTable.status eq ProductStatus.DRAFT) }) {
            it[status] = product.status
            it[updatedAt] = product.updatedAt
            it[updatedBy] = product.updatedBy.value
            it[publishedAt] = product.publishedAt
        } == 1

    private companion object {
        const val MIN_ID_DIGITS = 4
        val productIdSequence = Sequence("product_id_seq")
    }
}
