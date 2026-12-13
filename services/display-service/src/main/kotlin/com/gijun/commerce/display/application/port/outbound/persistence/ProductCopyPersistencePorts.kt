package com.gijun.commerce.display.application.port.outbound.persistence

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel

interface ProductCopyQueryPersistencePort {
    suspend fun findByIds(productIds: Collection<ProductId>): List<ProductCopyModel>
}
