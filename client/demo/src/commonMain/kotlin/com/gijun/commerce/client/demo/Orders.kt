package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.ProductStatus
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.OrderQuery
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.rule.PaymentWindow

internal const val ORDER_AMOUNT_REFUSED = "주문 금액이 받을 수 있는 한도를 넘었습니다"

internal fun DemoState.ordersOf(
    userId: String,
    status: OrderStatus?,
): List<OrderRecord> =
    orders
        .filter { it.userId == userId && (status == null || it.status == status) }
        .sortedWith(compareByDescending<OrderRecord> { it.placedAt }.thenByDescending { it.orderId })

internal data class OrderRecordPage(
    val items: List<OrderRecord>,
    val nextCursor: String?,
)

internal object OrderCursor {
    private const val SEPARATOR = '~'

    fun encode(record: OrderRecord): String = record.placedAt.toString() + SEPARATOR + record.orderId

    fun decode(cursor: String): Pair<Long, String> {
        val placedAt = cursor.substringBefore(SEPARATOR, "").toLongOrNull()
        val orderId = cursor.substringAfter(SEPARATOR, "")
        if (placedAt == null || !CommerceRules.isOrderId(orderId)) fail(ApiErrorCode.INVALID_REQUEST)
        return placedAt to orderId
    }
}

internal fun DemoState.orderPage(
    userId: String,
    query: OrderQuery,
): OrderRecordPage {
    if (!CommerceRules.isPageSize(query.size)) fail(ApiErrorCode.INVALID_REQUEST)
    val size = query.size
    val matched = ordersOf(userId, query.status)
    val rest =
        query.cursor?.let { cursor ->
            val (placedAt, orderId) = OrderCursor.decode(cursor)
            matched.filter { it.placedAt < placedAt || (it.placedAt == placedAt && it.orderId < orderId) }
        } ?: matched
    val items = rest.take(size)
    val next = if (rest.size > size) OrderCursor.encode(items.last()) else null
    return OrderRecordPage(items, next)
}

internal fun DemoState.findOrder(
    userId: String,
    orderId: String,
): OrderRecord = orders.firstOrNull { it.orderId == orderId && it.userId == userId } ?: fail(ApiErrorCode.ORDER_NOT_FOUND)

internal fun DemoState.placeOrder(
    userId: String,
    idempotencyKey: String,
    shippingAddress: ShippingAddress,
    now: Long,
): Change<OrderRecord> {
    val recipientName = shippingAddress.recipientName.trim()
    val recipientPhone = shippingAddress.recipientPhone.trim()
    val address = shippingAddress.address.trim()
    val addressAccepted =
        CommerceRules.isRecipientName(recipientName) && CommerceRules.isRecipientPhone(recipientPhone) && CommerceRules.isAddress(address)
    if (idempotencyKey.isBlank() || !addressAccepted) fail(ApiErrorCode.INVALID_REQUEST)
    val earlier = orders.firstOrNull { it.userId == userId && it.idempotencyKey == idempotencyKey }
    if (earlier != null) {
        val same = earlier.recipientName == recipientName && earlier.recipientPhone == recipientPhone && earlier.address == address
        if (!same) fail(ApiErrorCode.IDEMPOTENCY_KEY_REUSED)
        return Change(this, earlier)
    }
    val cart = cartOf(userId)
    if (cart.isEmpty()) fail(ApiErrorCode.CART_EMPTY)
    val lines =
        cart.mapIndexed { index, line ->
            val product =
                products.firstOrNull { it.productId == line.productId && it.status == ProductStatus.PUBLISHED }
                    ?: fail(ApiErrorCode.PRODUCT_NOT_ORDERABLE)
            val lineAmount = amountOrRefuse { OrderAmounts.lineAmount(product.price, line.quantity) }
            OrderLineRecord(index + 1, product.productId, product.name, product.price, line.quantity, lineAmount, product.imageUrl)
        }
    val amounts = amountOrRefuse { OrderAmounts.of(lines.map { it.lineAmount }) }
    if (!amounts.withinLimit) throw ApiException.ofStatus(ApiException.UNPROCESSABLE, ORDER_AMOUNT_REFUSED)
    val (withId, orderId) = nextUuid()
    val placed =
        OrderRecord(
            orderId = orderId,
            userId = userId,
            status = OrderStatus.PENDING,
            itemsAmount = amounts.itemsAmount,
            shippingFee = amounts.shippingFee,
            totalAmount = amounts.totalAmount,
            recipientName = recipientName,
            recipientPhone = recipientPhone,
            address = address,
            idempotencyKey = idempotencyKey,
            placedAt = now,
            lines = lines,
        )
    return Change(withId.copy(orders = withId.orders + placed), placed)
}

internal fun DemoState.cancelOrder(
    userId: String,
    orderId: String,
): Change<OrderRecord> {
    val found = findOrder(userId, orderId)
    if (found.status != OrderStatus.AWAITING_PAYMENT) fail(ApiErrorCode.INVALID_ORDER_STATE)
    val cancelled = found.copy(status = OrderStatus.CANCELLED, cancelReason = CancelReason.USER_REQUESTED)
    return Change(releaseStock(found.lines).replaceOrder(cancelled), cancelled)
}

internal fun DemoState.settle(
    now: Long,
    reservationDelayMillis: Long,
): DemoState {
    var current = this
    while (true) {
        val due =
            current.orders
                .mapNotNull { order -> order.dueAt(reservationDelayMillis)?.takeIf { it <= now }?.let { it to order } }
                .minWithOrNull(compareBy({ it.first }, { it.second.placedAt }, { it.second.orderId }))
                ?: return current
        current = current.applyDue(due.second, due.first)
    }
}

private fun OrderRecord.dueAt(reservationDelayMillis: Long): Long? =
    when (status) {
        OrderStatus.PENDING -> placedAt + reservationDelayMillis
        OrderStatus.AWAITING_PAYMENT -> paymentDeadline?.let { PaymentWindow.expiresAt(it) + 1 }
        else -> null
    }

private fun DemoState.applyDue(
    order: OrderRecord,
    at: Long,
): DemoState =
    when (order.status) {
        OrderStatus.PENDING -> {
            val rejection = Reservation.judge(order.lines, stocks)
            if (rejection != null) {
                replaceOrder(order.copy(status = OrderStatus.REJECTED, rejectReason = rejection.reason, shortages = rejection.shortages))
            } else {
                val confirmed = order.copy(status = OrderStatus.AWAITING_PAYMENT, paymentDeadline = PaymentWindow.deadline(at))
                reserveStock(order.lines).replaceOrder(confirmed).clearOrderedCartLines(confirmed)
            }
        }
        OrderStatus.AWAITING_PAYMENT -> {
            val expired = order.copy(status = OrderStatus.CANCELLED, cancelReason = CancelReason.PAYMENT_EXPIRED)
            releaseStock(order.lines).replaceOrder(expired)
        }
        else -> this
    }

internal fun DemoState.replaceOrder(changed: OrderRecord): DemoState =
    copy(orders = orders.map { if (it.orderId == changed.orderId) changed else it })

private fun <T> amountOrRefuse(block: () -> T): T =
    try {
        block()
    } catch (_: ArithmeticException) {
        throw ApiException.ofStatus(ApiException.UNPROCESSABLE, ORDER_AMOUNT_REFUSED)
    }
