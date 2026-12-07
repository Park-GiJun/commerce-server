package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.OrderQuery
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.model.Shortage
import com.gijun.commerce.client.demo.DemoFixture.Companion.ADDRESS
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PRICE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_STOCK
import com.gijun.commerce.client.demo.DemoFixture.Companion.DELAY
import com.gijun.commerce.client.demo.DemoFixture.Companion.GOOD_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.MINUTE
import com.gijun.commerce.client.demo.DemoFixture.Companion.OTHER
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR_PRICE
import com.gijun.commerce.client.demo.DemoFixture.Companion.SLIM_KEYBOARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.SLIM_KEYBOARD_STOCK
import com.gijun.commerce.client.demo.DemoFixture.Companion.SOLD_OUT
import com.gijun.commerce.client.demo.DemoFixture.Companion.START
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class OrderTest {
    private val demo = DemoFixture()
    private val api = demo.api

    @Test
    fun orderIsPendingUntilStockIsReservedThenAwaitsPaymentForThirtyMinutes() =
        runTest {
            api.setCartLine(APPLE, 2)
            val placed = api.placeOrder("order-1", ADDRESS)
            assertEquals(OrderStatus.PENDING, placed.status)
            assertEquals(OrderStatus.PENDING, api.order(placed.orderId).status)
            assertNull(api.order(placed.orderId).paymentDeadlineMillis)
            assertEquals(APPLE_STOCK, demo.available(APPLE))
            assertEquals(1, api.cart().lines.size)

            demo.advance(DELAY - 1)
            assertEquals(OrderStatus.PENDING, api.order(placed.orderId).status)
            demo.advance(1)
            val order = api.order(placed.orderId)
            assertEquals(OrderStatus.AWAITING_PAYMENT, order.status)
            assertEquals(START + DELAY + 30 * MINUTE, order.paymentDeadlineMillis)
            assertEquals(APPLE_STOCK - 2, demo.available(APPLE))
            assertEquals(2, demo.reserved(APPLE))
            assertTrue(api.cart().lines.isEmpty())
        }

    @Test
    fun amountsAreUnitPriceTimesQuantityPlusShippingFee() =
        runTest {
            api.setCartLine(APPLE, 2)
            val small = api.order(api.placeOrder("order-1", ADDRESS).orderId)
            assertEquals(APPLE_PRICE * 2, small.lines.single().lineAmount)
            assertEquals(APPLE_PRICE, small.lines.single().unitPrice)
            assertEquals(37_800, small.itemsAmount)
            assertEquals(3_000, small.shippingFee)
            assertEquals(40_800, small.totalAmount)
            assertEquals(ADDRESS, small.shippingAddress)

            api.setCartLine(PEAR, 1)
            val large = api.order(api.placeOrder("order-2", ADDRESS).orderId)
            assertEquals(listOf(1, 2), large.lines.map { it.lineNo })
            assertEquals(APPLE_PRICE * 2 + PEAR_PRICE, large.itemsAmount)
            assertEquals(0, large.shippingFee)
            assertEquals(large.itemsAmount, large.totalAmount)
        }

    @Test
    fun wholeOrderIsRejectedWhenAnyLineIsShort() =
        runTest {
            api.setCartLine(APPLE, 2)
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK + 1)
            val placed = api.placeOrder("order-1", ADDRESS)
            demo.advance(DELAY)

            val order = api.order(placed.orderId)
            assertEquals(OrderStatus.REJECTED, order.status)
            assertEquals(ReservationRejectReason.OUT_OF_STOCK, order.rejectReason)
            assertNull(order.paymentDeadlineMillis)
            assertEquals(APPLE_STOCK, demo.available(APPLE))
            assertEquals(0, demo.reserved(APPLE))
            assertEquals(SLIM_KEYBOARD_STOCK, demo.available(SLIM_KEYBOARD))
            assertEquals(2, api.cart().lines.size)
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.pay("pay-1", placed.orderId, GOOD_CARD) }
        }

    @Test
    fun soldOutProductCanBeCartedButItsOrderIsRejected() =
        runTest {
            val orderId = demo.confirmedOrder(SOLD_OUT)
            assertEquals(OrderStatus.REJECTED, api.order(orderId).status)
        }

    @Test
    fun earlierOrderTakesTheLastStock() =
        runTest {
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK)
            val first = api.placeOrder("order-1", ADDRESS)
            demo.advance(1)
            demo.user = OTHER
            api.setCartLine(SLIM_KEYBOARD, 1)
            val second = api.placeOrder("order-1", ADDRESS)
            demo.advance(DELAY)

            assertEquals(OrderStatus.REJECTED, api.order(second.orderId).status)
            demo.user = DemoFixture.BUYER
            assertEquals(OrderStatus.AWAITING_PAYMENT, api.order(first.orderId).status)
            assertEquals(0, demo.available(SLIM_KEYBOARD))
        }

    @Test
    fun lineChangedAfterPlacingStaysInCart() =
        runTest {
            api.setCartLine(APPLE, 1)
            api.setCartLine(PEAR, 1)
            val placed = api.placeOrder("order-1", ADDRESS)
            demo.advance(1)
            api.setCartLine(PEAR, 3)
            demo.advance(DELAY)

            assertEquals(OrderStatus.AWAITING_PAYMENT, api.order(placed.orderId).status)
            assertEquals(listOf(PEAR), api.cart().lines.map { it.productId })
            assertEquals(3, api.cart().lines.single().quantity)
            assertEquals(1, api.order(placed.orderId).lines.first { it.productId == PEAR }.quantity)
        }

    @Test
    fun emptyCartAndBlankAddressAreRefused() =
        runTest {
            assertApiError(ApiErrorCode.CART_EMPTY) { api.placeOrder("order-1", ADDRESS) }
            api.setCartLine(APPLE, 1)
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.placeOrder("order-1", ADDRESS.copy(address = " ")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.placeOrder(" ", ADDRESS) }
            assertTrue(api.orders().items.isEmpty())
        }

    @Test
    fun sameKeyReturnsSameOrderAndDifferentAddressIsRefused() =
        runTest {
            api.setCartLine(APPLE, 1)
            val first = api.placeOrder("order-1", ADDRESS)
            demo.advance(DELAY)
            val again = api.placeOrder("order-1", ADDRESS)
            assertEquals(first.orderId, again.orderId)
            assertEquals(OrderStatus.AWAITING_PAYMENT, again.status)
            assertEquals(1, api.orders().items.size)
            assertApiError(ApiErrorCode.IDEMPOTENCY_KEY_REUSED) { api.placeOrder("order-1", ADDRESS.copy(address = "다른 주소")) }

            assertApiError(ApiErrorCode.CART_EMPTY) { api.placeOrder("order-2", ADDRESS) }
            api.setCartLine(APPLE, 1)
            assertEquals(OrderStatus.PENDING, api.placeOrder("order-2", ADDRESS).status)
            assertEquals(2, api.orders().items.size)
        }

    @Test
    fun amountOverLimitOrOverflowIsUnprocessable() =
        runTest {
            val pricey = demo.asAdmin { api.publishProduct(api.createProduct(APPLE_PEAR, "아주 비싼 상품", "", 2_000_000_000).productId) }
            api.setCartLine(pricey.productId, 99)
            assertStatusError(ApiException.UNPROCESSABLE) { api.placeOrder("order-1", ADDRESS) }
            api.removeCartLine(pricey.productId)

            val huge = demo.asAdmin { api.publishProduct(api.createProduct(APPLE_PEAR, "넘치는 상품", "", Long.MAX_VALUE).productId) }
            api.setCartLine(huge.productId, 2)
            assertStatusError(ApiException.UNPROCESSABLE) { api.placeOrder("order-1", ADDRESS) }
            assertTrue(api.orders().items.isEmpty())
        }

    @Test
    fun memberCancelsOnlyWhileAwaitingPaymentAndStockReturns() =
        runTest {
            api.setCartLine(APPLE, 2)
            val placed = api.placeOrder("order-1", ADDRESS)
            assertApiError(ApiErrorCode.INVALID_ORDER_STATE) { api.cancelOrder(placed.orderId) }
            demo.advance(DELAY)

            val cancelled = api.cancelOrder(placed.orderId)
            assertEquals(OrderStatus.CANCELLED, cancelled.status)
            assertEquals(CancelReason.USER_REQUESTED, cancelled.cancelReason)
            assertEquals(APPLE_STOCK, demo.available(APPLE))
            assertEquals(0, demo.reserved(APPLE))
            assertApiError(ApiErrorCode.INVALID_ORDER_STATE) { api.cancelOrder(placed.orderId) }
            assertApiError(ApiErrorCode.PAYMENT_NOT_ALLOWED) { api.pay("pay-1", placed.orderId, GOOD_CARD) }
        }

    @Test
    fun unpaidOrderExpiresFiveMinutesAfterDeadlineAndStockReturns() =
        runTest {
            val orderId = demo.confirmedOrder(APPLE, 2)
            demo.advance(35 * MINUTE)
            assertEquals(OrderStatus.AWAITING_PAYMENT, api.order(orderId).status)
            assertEquals(2, demo.reserved(APPLE))

            demo.advance(1)
            val expired = api.order(orderId)
            assertEquals(OrderStatus.CANCELLED, expired.status)
            assertEquals(CancelReason.PAYMENT_EXPIRED, expired.cancelReason)
            assertEquals(APPLE_STOCK, demo.available(APPLE))
            assertEquals(0, demo.reserved(APPLE))
        }

    @Test
    fun expiredReservationFreesStockForLaterOrder() =
        runTest {
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK)
            val first = api.placeOrder("order-1", ADDRESS)
            demo.advance(40 * MINUTE)
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK)
            val second = api.placeOrder("order-2", ADDRESS)
            demo.advance(DELAY)

            assertEquals(OrderStatus.CANCELLED, api.order(first.orderId).status)
            assertEquals(OrderStatus.AWAITING_PAYMENT, api.order(second.orderId).status)
            assertEquals(listOf(second.orderId, first.orderId), api.orders().items.map { it.orderId })
            assertEquals(listOf(first.orderId), api.orders(OrderQuery(OrderStatus.CANCELLED)).items.map { it.orderId })
        }

    @Test
    fun orderListIsNewestFirstAndPagedByCursor() =
        runTest {
            val pageSize = CommerceRules.PAGE_SIZE_DEFAULT
            val placed =
                (1..pageSize + 2).map { index ->
                    api.setCartLine(APPLE, 1)
                    val orderId = api.placeOrder("order-$index", ADDRESS).orderId
                    demo.advance(DELAY)
                    orderId
                }
            api.cancelOrder(placed.first())

            val first = api.orders()
            assertEquals(placed.reversed().take(pageSize), first.items.map { it.orderId })
            val second = api.orders(OrderQuery(cursor = first.nextCursor))
            assertEquals(placed.reversed().drop(pageSize), second.items.map { it.orderId })
            assertNull(second.nextCursor)

            val waiting = api.orders(OrderQuery(OrderStatus.AWAITING_PAYMENT))
            assertEquals(pageSize, waiting.items.size)
            val waitingRest = api.orders(OrderQuery(OrderStatus.AWAITING_PAYMENT, waiting.nextCursor))
            assertEquals(listOf(placed[1]), waitingRest.items.map { it.orderId })
            assertEquals(listOf(placed.first()), api.orders(OrderQuery(OrderStatus.CANCELLED)).items.map { it.orderId })
            assertNull(api.orders(OrderQuery(OrderStatus.CANCELLED)).nextCursor)
        }

    @Test
    fun malformedOrderCursorIsInvalidRequest() =
        runTest {
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.orders(OrderQuery(cursor = "nowhere")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.orders(OrderQuery(cursor = "12~not-an-order")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.orders(OrderQuery(size = 0)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.orders(OrderQuery(size = CommerceRules.PAGE_SIZE_MAX + 1)) }
        }

    @Test
    fun orderListTakesPageSize() =
        runTest {
            val placed =
                (1..3).map { index ->
                    api.setCartLine(APPLE, 1)
                    api.placeOrder("order-$index", ADDRESS).orderId.also { demo.advance(DELAY) }
                }
            val first = api.orders(OrderQuery(size = 2))
            assertEquals(placed.reversed().take(2), first.items.map { it.orderId })
            assertEquals(listOf(placed.first()), api.orders(OrderQuery(cursor = first.nextCursor, size = 2)).items.map { it.orderId })
        }

    @Test
    fun rejectedOrderKeepsShortagesAndShowsThemOnDetailOnly() =
        runTest {
            api.setCartLine(APPLE, 1)
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK + 2)
            api.setCartLine(SOLD_OUT, 1)
            val orderId = api.placeOrder("order-1", ADDRESS).orderId
            demo.advance(DELAY)
            val order = api.order(orderId)
            assertEquals(OrderStatus.REJECTED, order.status)
            assertEquals(
                listOf(Shortage(SOLD_OUT, 1, 0), Shortage(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK + 2, SLIM_KEYBOARD_STOCK)),
                order.shortages.sortedBy { it.productId },
            )
            assertTrue(api.orders().items.single().shortages.isEmpty())

            demo.asAdmin { api.receiveStock("r-1", SOLD_OUT, 5) }
            assertEquals(0L, api.order(orderId).shortages.first { it.productId == SOLD_OUT }.available)
            api.removeCartLine(SLIM_KEYBOARD)
            api.removeCartLine(SOLD_OUT)
            assertTrue(api.order(demo.confirmedOrder(APPLE, 1, "order-2")).shortages.isEmpty())
        }

    @Test
    fun shippingAddressFollowsValueRules() =
        runTest {
            api.setCartLine(APPLE, 1)
            val longName = "가".repeat(CommerceRules.RECIPIENT_NAME_MAX_LENGTH + 1)
            val longAddress = "가".repeat(CommerceRules.ADDRESS_MAX_LENGTH + 1)
            listOf(
                ADDRESS.copy(recipientName = longName),
                ADDRESS.copy(address = longAddress),
                ADDRESS.copy(recipientPhone = "010 0000 0000"),
                ADDRESS.copy(recipientPhone = "010-0000"),
                ADDRESS.copy(recipientPhone = "010-0000-00000"),
                ADDRESS.copy(recipientPhone = "+82-10-0000-00"),
                ADDRESS.copy(recipientName = " "),
            ).forEach { address -> assertApiError(ApiErrorCode.INVALID_REQUEST) { api.placeOrder("order-1", address) } }
            assertTrue(api.orders().items.isEmpty())

            val edge =
                ShippingAddress(
                    "가".repeat(CommerceRules.RECIPIENT_NAME_MAX_LENGTH),
                    "021234567",
                    "가".repeat(CommerceRules.ADDRESS_MAX_LENGTH),
                )
            assertEquals(OrderStatus.PENDING, api.placeOrder("order-1", edge).status)
        }

    @Test
    fun orderBelongsToOneMember() =
        runTest {
            val orderId = demo.confirmedOrder()
            demo.user = OTHER
            assertTrue(api.orders().items.isEmpty())
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.order(orderId) }
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.cancelOrder(orderId) }
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.pay("pay-1", orderId, GOOD_CARD) }
            assertTrue(api.payments(orderId).isEmpty())
            assertTrue(api.shipments(orderId).isEmpty())

            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.orders() }
            assertStatusError(ApiException.UNAUTHORIZED) { api.placeOrder("order-9", ADDRESS) }
        }
}
