package com.gijun.commerce.display.infrastructure.adapter.outbound.persistence.productcopy

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.display.application.port.outbound.persistence.ProductCopyQueryPersistencePort
import com.gijun.commerce.display.domain.productcopy.model.ProductCopyModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.r2dbc.selectAll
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
