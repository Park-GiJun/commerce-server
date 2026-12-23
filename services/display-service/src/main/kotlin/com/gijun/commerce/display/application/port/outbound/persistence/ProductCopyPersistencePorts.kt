package com.gijun.commerce.display.application.port.outbound.persistence

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyBackfillModel
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import java.time.Instant

interface ProductCopyQueryPersistencePort {
    fun findByIds(productIds: Collection<ProductId>): List<ProductCopyModel>
}

interface ProductCopyCommandPersistencePort {
    fun upsert(copy: ProductCopyModel)

    fun insertIfAbsent(copies: List<ProductCopyModel>): Int
}

interface ProductCopyBackfillPersistencePort {
    fun find(): ProductCopyBackfillModel?

    fun start(startedAt: Instant)

    fun advance(nextCursor: String)

    fun complete(completedAt: Instant)
}
