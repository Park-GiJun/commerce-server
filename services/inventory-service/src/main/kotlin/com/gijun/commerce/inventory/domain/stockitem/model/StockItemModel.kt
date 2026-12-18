package com.gijun.commerce.inventory.domain.stockitem.model

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity

data class StockItemModel(
    val productId: ProductId,
    val availableQuantity: Quantity,
    val reservedQuantity: Quantity,
) {
    fun receive(quantity: Quantity): StockItemModel {
        require(quantity > Quantity.ZERO) { "입고 수량은 1 이상이다: $quantity" }
        return copy(availableQuantity = availableQuantity + quantity)
    }

    companion object {
        fun create(productId: ProductId): StockItemModel =
            StockItemModel(
                productId = productId,
                availableQuantity = Quantity.ZERO,
                reservedQuantity = Quantity.ZERO,
            )
    }
}
