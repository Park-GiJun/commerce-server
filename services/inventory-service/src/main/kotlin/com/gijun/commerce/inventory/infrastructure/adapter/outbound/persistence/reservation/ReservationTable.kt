package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.reservation

import com.gijun.commerce.inventory.domain.reservation.enums.ReservationStatus
import com.gijun.commerce.shared.infrastructure.persistence.instant
import org.jetbrains.exposed.v1.core.Table

object ReservationTable : Table("reservation") {
    val orderId = varchar("order_id", 36)
    val userId = varchar("user_id", 36)
    val status = enumerationByName<ReservationStatus>("status", 16)
    val reservedAt = instant("reserved_at")
    val closedAt = instant("closed_at").nullable()

    override val primaryKey = PrimaryKey(orderId)

    const val PK = "pk_reservation"
}
