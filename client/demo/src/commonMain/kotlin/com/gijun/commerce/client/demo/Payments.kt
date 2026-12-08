package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentDeclineReason
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.rule.CardNumber
import com.gijun.commerce.client.core.rule.PaymentWindow

internal object MockPg {
    fun judge(cardLast4: String): PaymentDeclineReason? =
        when (cardLast4) {
            CommerceRules.CARD_SUFFIX_INSUFFICIENT_FUNDS -> PaymentDeclineReason.INSUFFICIENT_FUNDS
            CommerceRules.CARD_SUFFIX_CARD_EXPIRED -> PaymentDeclineReason.CARD_EXPIRED
            else -> null
        }
}

internal fun DemoState.paymentsOf(
    userId: String,
    orderId: String,
): List<PaymentRecord> =
    payments
        .filter { it.userId == userId && it.orderId == orderId }
        .sortedWith(compareBy({ it.requestedAt }, { it.paymentId }))

internal fun DemoState.pay(
    userId: String,
    idempotencyKey: String,
    orderId: String,
    cardNumber: String,
    now: Long,
): Change<PaymentRecord> {
    if (idempotencyKey.isBlank() || !CardNumber.isValid(cardNumber)) fail(ApiErrorCode.INVALID_REQUEST)
    val cardLast4 = CardNumber.last4(cardNumber)
    val earlier = payments.firstOrNull { it.userId == userId && it.idempotencyKey == idempotencyKey }
    if (earlier != null) {
        if (earlier.orderId != orderId || earlier.cardLast4 != cardLast4) fail(ApiErrorCode.IDEMPOTENCY_KEY_REUSED)
        return Change(this, earlier)
    }
    val order = findOrder(userId, orderId)
    val deadline = order.paymentDeadline ?: fail(ApiErrorCode.ORDER_NOT_FOUND)
    if (order.status != OrderStatus.AWAITING_PAYMENT || !PaymentWindow.isOpen(now, deadline)) {
        fail(ApiErrorCode.PAYMENT_NOT_ALLOWED)
    }
    val (withId, paymentId) = nextUuid()
    val declineReason = MockPg.judge(cardLast4)
    val payment =
        PaymentRecord(
            paymentId = paymentId,
            orderId = orderId,
            userId = userId,
            amount = order.totalAmount,
            status = if (declineReason == null) PaymentStatus.APPROVED else PaymentStatus.DECLINED,
            cardLast4 = cardLast4,
            idempotencyKey = idempotencyKey,
            requestedAt = now,
            declineReason = declineReason,
        )
    val recorded = withId.copy(payments = withId.payments + payment)
    if (declineReason != null) return Change(recorded, payment)
    val (withShipmentId, shipmentId) = recorded.nextUuid()
    val shipment =
        ShipmentRecord(
            shipmentId = shipmentId,
            orderId = orderId,
            userId = userId,
            recipientName = order.recipientName,
            recipientPhone = order.recipientPhone,
            address = order.address,
            status = ShipmentStatus.READY,
            createdAt = now,
        )
    val paid =
        withShipmentId
            .commitStock(order.lines)
            .replaceOrder(order.copy(status = OrderStatus.PAID))
            .let { it.copy(shipments = it.shipments + shipment) }
            .recordPaidOrder(order, now)
    return Change(paid, payment)
}
