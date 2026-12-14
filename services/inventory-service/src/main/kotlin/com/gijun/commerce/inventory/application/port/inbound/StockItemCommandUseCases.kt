package com.gijun.commerce.inventory.application.port.inbound

import com.gijun.commerce.inventory.application.dto.command.CreateStockItemCommand

interface CreateStockItemUseCase {
    suspend fun createStockItem(command: CreateStockItemCommand)
}
