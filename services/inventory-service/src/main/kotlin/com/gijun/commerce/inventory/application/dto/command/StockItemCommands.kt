package com.gijun.commerce.inventory.application.dto.command

import com.gijun.commerce.contracts.vo.ProductId

data class CreateStockItemCommand(
    val eventId: String,
    val productId: ProductId,
) {
    init {
        require(eventId.isNotBlank()) { "eventId 는 비어 있을 수 없다" }
    }
}
