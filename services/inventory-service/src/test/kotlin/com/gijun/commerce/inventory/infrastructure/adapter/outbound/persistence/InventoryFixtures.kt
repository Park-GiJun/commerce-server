package com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence

import com.gijun.commerce.inventory.domain.reservation.enums.ReservationStatus
import com.gijun.commerce.inventory.domain.stockitem.enums.StockEventType
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.reservation.ReservationLineTable
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.reservation.ReservationTable
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem.StockEventTable
import com.gijun.commerce.inventory.infrastructure.adapter.outbound.persistence.stockitem.StockItemTable
import com.gijun.commerce.shared.testing.TestDatabase
import java.time.Instant
import org.jetbrains.exposed.v1.r2dbc.insert

object InventoryFixtures {
    const val MUG = "P0001"
    const val PLATE = "P0002"
    const val MEMBER = "0b9f4c1e-6f0a-4a57-9d55-1c2f3a4b5c6d"
    const val ORDER = "00000000-0000-4000-8000-000000000001"
    const val OTHER_ORDER = "00000000-0000-4000-8000-000000000002"
    const val RECEIPT_KEY = "receipt-key-1"
    val RESERVED_AT: Instant = Instant.parse("2026-12-14T01:00:00Z")
    val CLOSED_AT: Instant = Instant.parse("2026-12-14T01:10:00Z")

    suspend fun TestDatabase.insertStockItem(
        productId: String = MUG,
        available: Long = 0,
        reserved: Long = 0,
    ): String? =
        violationOf {
            StockItemTable.insert {
                it[StockItemTable.productId] = productId
                it[availableQuantity] = available
                it[reservedQuantity] = reserved
            }
        }

    suspend fun TestDatabase.insertStockEvent(
        eventType: StockEventType,
        availableDelta: Long,
        reservedDelta: Long,
        seq: Long = 1,
        refId: String = ORDER,
        productId: String = MUG,
        occurredAt: Instant = RESERVED_AT,
    ): String? =
        violationOf {
            StockEventTable.insert {
                it[StockEventTable.productId] = productId
                it[StockEventTable.seq] = seq
                it[StockEventTable.eventType] = eventType
                it[StockEventTable.availableDelta] = availableDelta
                it[StockEventTable.reservedDelta] = reservedDelta
                it[StockEventTable.refId] = refId
                it[StockEventTable.occurredAt] = occurredAt
            }
        }

    suspend fun TestDatabase.insertReservation(
        orderId: String = ORDER,
        status: ReservationStatus = ReservationStatus.RESERVED,
        reservedAt: Instant = RESERVED_AT,
        closedAt: Instant? = null,
    ): String? =
        violationOf {
            ReservationTable.insert {
                it[ReservationTable.orderId] = orderId
                it[userId] = MEMBER
                it[ReservationTable.status] = status
                it[ReservationTable.reservedAt] = reservedAt
                it[ReservationTable.closedAt] = closedAt
            }
        }

    suspend fun TestDatabase.insertReservationLine(
        orderId: String = ORDER,
        productId: String = MUG,
        quantity: Long = 2,
    ): String? =
        violationOf {
            ReservationLineTable.insert {
                it[ReservationLineTable.orderId] = orderId
                it[ReservationLineTable.productId] = productId
                it[ReservationLineTable.quantity] = quantity
            }
        }
}
