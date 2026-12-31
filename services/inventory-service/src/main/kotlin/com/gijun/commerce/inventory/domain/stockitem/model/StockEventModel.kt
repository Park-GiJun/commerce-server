package com.gijun.commerce.inventory.domain.stockitem.model

import com.gijun.commerce.contracts.vo.IdempotencyKey
import com.gijun.commerce.contracts.vo.ProductId
import com.gijun.commerce.contracts.vo.Quantity
import com.gijun.commerce.inventory.domain.stockitem.enums.StockEventType
import java.time.Instant

data class StockEventModel(
    val productId: ProductId,
    val seq: Long,
    val eventType: StockEventType,
    val availableDelta: Long,
    val reservedDelta: Long,
    val refId: String,
    val occurredAt: Instant,
) {
    init {
        require(seq > 0) { "원장의 seq 는 1 이상이다: $seq" }
        require(refId.isNotBlank()) { "원장의 ref_id 는 비어 있을 수 없다" }
        require(hasValidDeltas()) {
            "원장의 델타가 종류와 맞지 않는다: eventType=$eventType, availableDelta=$availableDelta, reservedDelta=$reservedDelta"
        }
    }

    fun isReceiptOf(quantity: Quantity): Boolean = eventType == StockEventType.RECEIVE && availableDelta == quantity.value

    private fun hasValidDeltas(): Boolean =
        when (eventType) {
            StockEventType.RECEIVE -> availableDelta > 0 && reservedDelta == 0L
            StockEventType.RESERVE -> availableDelta < 0 && reservedDelta == -availableDelta
            StockEventType.RELEASE -> availableDelta > 0 && reservedDelta == -availableDelta
            StockEventType.COMMIT -> availableDelta == 0L && reservedDelta < 0
        }

    companion object {
        fun receive(
            productId: ProductId,
            seq: Long,
            quantity: Quantity,
            idempotencyKey: IdempotencyKey,
            occurredAt: Instant,
        ): StockEventModel =
            StockEventModel(
                productId = productId,
                seq = seq,
                eventType = StockEventType.RECEIVE,
                availableDelta = quantity.value,
                reservedDelta = 0,
                refId = idempotencyKey.value,
                occurredAt = occurredAt,
            )
    }
}
