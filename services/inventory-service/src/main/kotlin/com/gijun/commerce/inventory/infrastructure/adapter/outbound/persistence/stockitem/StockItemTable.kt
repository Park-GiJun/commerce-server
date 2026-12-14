package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem

import org.jetbrains.exposed.v1.core.Table

object StockItemTable : Table("stock_item") {
    val productId = varchar("product_id", 10)
    val availableQuantity = long("available_quantity")
    val reservedQuantity = long("reserved_quantity")

    override val primaryKey = PrimaryKey(productId)

    const val CHK_AVAILABLE_QUANTITY = "chk_stock_item_available_quantity"
    const val CHK_RESERVED_QUANTITY = "chk_stock_item_reserved_quantity"
}
