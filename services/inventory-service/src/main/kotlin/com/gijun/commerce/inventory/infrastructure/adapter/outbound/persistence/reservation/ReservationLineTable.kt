package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.reservation

import org.jetbrains.exposed.v1.core.Table

object ReservationLineTable : Table("reservation_line") {
    val orderId = varchar("order_id", 36)
    val productId = varchar("product_id", 10)
    val quantity = long("quantity")

    override val primaryKey = PrimaryKey(orderId, productId)
}
