package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.core.model.ExactMath
import kotlinx.serialization.Serializable

@Serializable
internal data class ShortageRecord(
    val productId: String,
    val requested: Long,
    val available: Long,
)

internal data class ReservationRejection(
    val reason: ReservationRejectReason,
    val shortages: List<ShortageRecord>,
)

internal object Reservation {
    fun judge(
        lines: List<OrderLineRecord>,
        stocks: List<StockRecord>,
    ): ReservationRejection? {
        val byProduct = stocks.associateBy { it.productId }
        val unknown = lines.filter { it.productId !in byProduct }
        if (unknown.isNotEmpty()) {
            return ReservationRejection(
                ReservationRejectReason.UNKNOWN_PRODUCT,
                unknown.map { ShortageRecord(it.productId, it.quantity, 0) },
            )
        }
        val short =
            lines.mapNotNull { line ->
                val available = byProduct.getValue(line.productId).availableQuantity
                if (available < line.quantity) ShortageRecord(line.productId, line.quantity, available) else null
            }
        return if (short.isEmpty()) null else ReservationRejection(ReservationRejectReason.OUT_OF_STOCK, short)
    }
}

internal fun DemoState.findStock(productId: String): StockRecord {
    findProduct(productId)
    return stocks.firstOrNull { it.productId == productId } ?: fail(ApiErrorCode.PRODUCT_NOT_FOUND)
}

internal fun DemoState.receiveStock(
    idempotencyKey: String,
    productId: String,
    quantity: Long,
): Change<StockRecord> {
    if (quantity <= 0 || idempotencyKey.isBlank()) fail(ApiErrorCode.INVALID_REQUEST)
    val stock = findStock(productId)
    val earlier = receipts.firstOrNull { it.productId == productId && it.idempotencyKey == idempotencyKey }
    if (earlier != null) {
        if (earlier.quantity != quantity) fail(ApiErrorCode.IDEMPOTENCY_KEY_REUSED)
        return Change(this, stock)
    }
    val received = stock.copy(availableQuantity = ExactMath.add(stock.availableQuantity, quantity))
    val next = replaceStock(received).let { it.copy(receipts = it.receipts + ReceiptRecord(productId, idempotencyKey, quantity)) }
    return Change(next, received)
}

internal fun DemoState.reserveStock(lines: List<OrderLineRecord>): DemoState =
    moveStock(lines) { stock, quantity ->
        stock.copy(
            availableQuantity = stock.availableQuantity - quantity,
            reservedQuantity = stock.reservedQuantity + quantity,
        )
    }

internal fun DemoState.releaseStock(lines: List<OrderLineRecord>): DemoState =
    moveStock(lines) { stock, quantity ->
        stock.copy(
            availableQuantity = stock.availableQuantity + quantity,
            reservedQuantity = stock.reservedQuantity - quantity,
        )
    }

internal fun DemoState.commitStock(lines: List<OrderLineRecord>): DemoState =
    moveStock(lines) { stock, quantity -> stock.copy(reservedQuantity = stock.reservedQuantity - quantity) }

private fun DemoState.moveStock(
    lines: List<OrderLineRecord>,
    move: (StockRecord, Long) -> StockRecord,
): DemoState {
    val quantities = lines.associate { it.productId to it.quantity }
    val moved =
        stocks.map { stock ->
            val quantity = quantities[stock.productId] ?: return@map stock
            move(stock, quantity).also {
                check(it.availableQuantity >= 0 && it.reservedQuantity >= 0) { "재고가 음수가 될 수 없습니다" }
            }
        }
    return copy(stocks = moved)
}

private fun DemoState.replaceStock(changed: StockRecord): DemoState =
    copy(stocks = stocks.map { if (it.productId == changed.productId) changed else it })
