package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyBackfillPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyCommandPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyQueryPersistencePort
import com.gijun.commerce.display.domain.productcopy.enums.BackfillSource
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyBackfillModel
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import java.time.Instant
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.insertIgnore
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.update
import org.jetbrains.exposed.v1.r2dbc.upsert
import org.springframework.stereotype.Component

@Component
class ProductCopyQueryPersistenceAdapter : ProductCopyQueryPersistencePort {
    override suspend fun findByIds(productIds: Collection<ProductId>): List<ProductCopyModel> =
        if (productIds.isEmpty()) {
            emptyList()
        } else {
            ProductCopyTable
                .selectAll()
                .where { ProductCopyTable.productId inList productIds.map { it.value } }
                .map(ProductCopyTable::toModel)
                .toList()
        }
}

@Component
class ProductCopyCommandPersistenceAdapter : ProductCopyCommandPersistencePort {
    override suspend fun upsert(copy: ProductCopyModel) {
        ProductCopyTable.upsert { assign(it, copy) }
    }

    override suspend fun insertIfAbsent(copies: List<ProductCopyModel>): Int =
        copies.sumOf { copy -> ProductCopyTable.insertIgnore { assign(it, copy) }.insertedCount }
}

@Component
class ProductCopyBackfillPersistenceAdapter : ProductCopyBackfillPersistencePort {
    override suspend fun find(): ProductCopyBackfillModel? =
        ProductCopyBackfillTable
            .selectAll()
            .where { catalogProduct() }
            .map {
                ProductCopyBackfillModel(
                    nextCursor = it[ProductCopyBackfillTable.nextCursor],
                    startedAt = it[ProductCopyBackfillTable.startedAt],
                    completedAt = it[ProductCopyBackfillTable.completedAt],
                )
            }.singleOrNull()

    override suspend fun start(startedAt: Instant) {
        ProductCopyBackfillTable.insert {
            it[backfillSource] = BackfillSource.CATALOG_PRODUCT
            it[ProductCopyBackfillTable.startedAt] = startedAt
        }
    }

    override suspend fun advance(nextCursor: String) {
        val updated = ProductCopyBackfillTable.update({ catalogProduct() }) { it[ProductCopyBackfillTable.nextCursor] = nextCursor }
        check(updated == 1) { "채우기 기록이 없다" }
    }

    override suspend fun complete(completedAt: Instant) {
        val updated = ProductCopyBackfillTable.update({ catalogProduct() }) { it[ProductCopyBackfillTable.completedAt] = completedAt }
        check(updated == 1) { "채우기 기록이 없다" }
    }

    private fun catalogProduct() = ProductCopyBackfillTable.backfillSource eq BackfillSource.CATALOG_PRODUCT
}
