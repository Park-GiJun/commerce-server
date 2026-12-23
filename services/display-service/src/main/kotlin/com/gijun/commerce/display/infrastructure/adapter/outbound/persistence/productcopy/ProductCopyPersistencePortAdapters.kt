package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyBackfillPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyCommandPersistencePort
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyQueryPersistencePort
import com.gijun.commerce.display.domain.productcopy.enums.BackfillSource
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyBackfillModel
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import java.time.Instant
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.upsert
import org.springframework.stereotype.Component

@Component
class ProductCopyQueryPersistenceAdapter : ProductCopyQueryPersistencePort {
    override fun findByIds(productIds: Collection<ProductId>): List<ProductCopyModel> =
        if (productIds.isEmpty()) {
            emptyList()
        } else {
            ProductCopyTable
                .selectAll()
                .where { ProductCopyTable.productId inList productIds.map { it.value } }
                .map(ProductCopyTable::toModel)
        }
}

@Component
class ProductCopyCommandPersistenceAdapter : ProductCopyCommandPersistencePort {
    override fun upsert(copy: ProductCopyModel) {
        ProductCopyTable.upsert { assign(it, copy) }
    }

    override fun insertIfAbsent(copies: List<ProductCopyModel>): Int =
        copies.sumOf { copy -> ProductCopyTable.insertIgnore { assign(it, copy) }.insertedCount }
}

@Component
class ProductCopyBackfillPersistenceAdapter : ProductCopyBackfillPersistencePort {
    override fun find(): ProductCopyBackfillModel? =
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

    override fun start(startedAt: Instant) {
        ProductCopyBackfillTable.insert {
            it[backfillSource] = BackfillSource.CATALOG_PRODUCT
            it[ProductCopyBackfillTable.startedAt] = startedAt
        }
    }

    override fun advance(nextCursor: String) {
        val updated = ProductCopyBackfillTable.update({ catalogProduct() }) { it[ProductCopyBackfillTable.nextCursor] = nextCursor }
        check(updated == 1) { "채우기 기록이 없다" }
    }

    override fun complete(completedAt: Instant) {
        val updated = ProductCopyBackfillTable.update({ catalogProduct() }) { it[ProductCopyBackfillTable.completedAt] = completedAt }
        check(updated == 1) { "채우기 기록이 없다" }
    }

    private fun catalogProduct() = ProductCopyBackfillTable.backfillSource eq BackfillSource.CATALOG_PRODUCT
}
