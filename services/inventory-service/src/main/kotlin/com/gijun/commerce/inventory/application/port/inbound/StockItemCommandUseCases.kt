package com.gijun.commerce.inventory.application.port.inbound

import com.gijun.commerce.inventory.application.dto.command.CreateStockItemCommand
import com.gijun.commerce.inventory.application.dto.command.ReceiveStockItemCommand
import com.gijun.commerce.inventory.application.dto.result.StockItemResult

interface CreateStockItemUseCase {
    fun createStockItem(command: CreateStockItemCommand)
}

interface ReceiveStockItemUseCase {
    fun receiveStockItem(command: ReceiveStockItemCommand): StockItemResult
}
