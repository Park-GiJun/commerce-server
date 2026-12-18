package com.gijun.commerce.inventory.application.handler

import com.gijun.commerce.inventory.application.dto.command.CreateStockItemCommand
import com.gijun.commerce.inventory.application.port.inbound.CreateStockItemUseCase
import com.gijun.commerce.inventory.application.port.outbound.persistence.StockItemCommandPersistencePort
import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel
import com.gijun.commerce.shared.application.port.outbound.ProcessedEventPersistencePort
import com.gijun.commerce.shared.application.port.outbound.TransactionPort
import org.springframework.stereotype.Service

@Service
class StockItemCommandHandler(
    private val transactions: TransactionPort,
    private val stockItems: StockItemCommandPersistencePort,
    private val processedEvents: ProcessedEventPersistencePort,
) : CreateStockItemUseCase {
    override suspend fun createStockItem(command: CreateStockItemCommand) {
        transactions.write {
            if (processedEvents.markProcessed(PRODUCT_PUBLISHED_CONSUMER, command.eventId)) {
                stockItems.insertIfAbsent(StockItemModel.create(command.productId))
            }
        }
    }

    companion object {
        const val PRODUCT_PUBLISHED_CONSUMER = "inventory-service.product-published"
    }
}
