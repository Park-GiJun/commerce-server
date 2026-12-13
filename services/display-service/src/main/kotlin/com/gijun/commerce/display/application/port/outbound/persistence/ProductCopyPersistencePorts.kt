package com.gijun.commerce.display.application.port.outbound.persistence

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyBackfillModel
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import java.time.Instant

interface ProductCopyQueryPersistencePort {
    suspend fun findByIds(productIds: Collection<ProductId>): List<ProductCopyModel>
}

interface ProductCopyCommandPersistencePort {
    suspend fun upsert(copy: ProductCopyModel)

    suspend fun insertIfAbsent(copies: List<ProductCopyModel>): Int
}

interface ProductCopyBackfillPersistencePort {
    suspend fun find(): ProductCopyBackfillModel?

    suspend fun start(startedAt: Instant)

    suspend fun advance(nextCursor: String)

    suspend fun complete(completedAt: Instant)
}
