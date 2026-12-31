package com.gijun.commerce.inventory.application.dto.result

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity
import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel

data class StockItemResult(
    val productId: ProductId,
    val availableQuantity: Quantity,
    val reservedQuantity: Quantity,
) {
    companion object {
        fun from(model: StockItemModel): StockItemResult =
            StockItemResult(
                productId = model.productId,
                availableQuantity = model.availableQuantity,
                reservedQuantity = model.reservedQuantity,
            )
    }
}
