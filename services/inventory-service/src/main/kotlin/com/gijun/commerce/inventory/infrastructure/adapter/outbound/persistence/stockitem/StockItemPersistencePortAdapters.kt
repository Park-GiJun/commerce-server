package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem

import com.gijun.commerce.inventory.application.port.outbound.persistence.StockItemCommandPersistencePort
import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.springframework.stereotype.Component

@Component
class StockItemCommandPersistenceAdapter : StockItemCommandPersistencePort {
    override fun insertIfAbsent(model: StockItemModel): Boolean = StockItemTable.insertIgnore { assign(it, model) }.insertedCount == 1
}
