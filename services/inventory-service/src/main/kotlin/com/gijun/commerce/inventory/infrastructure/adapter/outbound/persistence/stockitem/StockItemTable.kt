package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem

import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity
import com.gijun.commerce.inventory.domain.stockitem.model.StockItemModel
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder

object StockItemTable : Table("stock_item") {
    val productId = varchar("product_id", 10)
    val availableQuantity = long("available_quantity")
    val reservedQuantity = long("reserved_quantity")

    override val primaryKey = PrimaryKey(productId)

    const val CHK_AVAILABLE_QUANTITY = "chk_stock_item_available_quantity"
    const val CHK_RESERVED_QUANTITY = "chk_stock_item_reserved_quantity"

    fun toModel(row: ResultRow): StockItemModel =
        StockItemModel(
            productId = ProductId(row[productId]),
            availableQuantity = Quantity(row[availableQuantity]),
            reservedQuantity = Quantity(row[reservedQuantity]),
        )

    fun assign(
        statement: UpdateBuilder<*>,
        model: StockItemModel,
    ) {
        statement[productId] = model.productId.value
        statement[availableQuantity] = model.availableQuantity.value
        statement[reservedQuantity] = model.reservedQuantity.value
    }
}
