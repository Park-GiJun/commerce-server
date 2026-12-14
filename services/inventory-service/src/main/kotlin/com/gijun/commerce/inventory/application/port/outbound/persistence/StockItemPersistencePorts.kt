package com.gijun.commerce.inventory.application.port.outbound.persistence

import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel

interface StockItemCommandPersistencePort {
    suspend fun insertIfAbsent(model: StockItemModel): Boolean
}
