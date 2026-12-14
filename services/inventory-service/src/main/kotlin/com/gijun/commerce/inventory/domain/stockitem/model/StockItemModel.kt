package com.gijun.commerce.inventory.domain.stockitem.model

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity

data class StockItemModel(
    val productId: ProductId,
    val availableQuantity: Quantity,
    val reservedQuantity: Quantity,
) {
    companion object {
        fun create(productId: ProductId): StockItemModel =
            StockItemModel(
                productId = productId,
                availableQuantity = Quantity.ZERO,
                reservedQuantity = Quantity.ZERO,
            )
    }
}
