package com.gijun.commerce.inventory.application.dto.command

import com.gijun.commerce.contracts.vo.IdempotencyKey
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity

data class CreateStockItemCommand(
    val eventId: String,
    val productId: ProductId,
) {
    init {
        require(eventId.isNotBlank()) { "eventId 는 비어 있을 수 없다" }
    }
}

data class ReceiveStockItemCommand(
    val productId: ProductId,
    val quantity: Quantity,
    val idempotencyKey: IdempotencyKey,
)
