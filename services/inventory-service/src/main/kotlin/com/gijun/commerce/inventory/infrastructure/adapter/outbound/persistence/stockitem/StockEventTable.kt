package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem

import com.gijun.commerce.inventory.domain.stockitem.enums.StockEventType
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object StockEventTable : Table("stock_event") {
    val productId = varchar("product_id", 10)
    val seq = long("seq")
    val eventType = enumerationByName<StockEventType>("event_type", 16)
    val availableDelta = long("available_delta")
    val reservedDelta = long("reserved_delta")
    val refId = varchar("ref_id", 64)
    val occurredAt = instant("occurred_at")

    override val primaryKey = PrimaryKey(productId, seq)

    const val PK = "pk_stock_event"
    const val UQ_TYPE_REF_PRODUCT = "uq_stock_event_type_ref_product"
}
