package com.gijun.commerce.inventory.application.port.outbound.persistence

import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel

interface StockItemCommandPersistencePort {
    fun insertIfAbsent(model: StockItemModel): Boolean
}
