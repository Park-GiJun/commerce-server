package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentDeclineReason
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.model.AdminShipmentQuery
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.store.StorageKeys
import com.gijun.commerce.client.demo.DemoFixture.Companion.ADDRESS
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_STOCK
import com.gijun.commerce.client.demo.DemoFixture.Companion.EXPIRED_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.GOOD_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.MINUTE
import com.gijun.commerce.client.demo.DemoFixture.Companion.NO_FUNDS_CARD
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class PaymentShipmentTest {
    private val demo = DemoFixture()
    private val api = demo.api

    @Test
    fun mockPgDeclinesByLastFourDigits() {
        assertEquals(PaymentDeclineReason.INSUFFICIENT_FUNDS, MockPg.judge("0000"))
        assertEquals(PaymentDeclineReason.CARD_EXPIRED, MockPg.judge("9999"))
        assertNull(MockPg.judge("1111"))
        assertNull(MockPg.judge("0001"))
    }

    @Test
    fun approvalPaysOrderCommitsStockAndCreatesShipment() =
        runTest {
            val orderId = demo.confirmedOrder(APPLE, 2)
            val total = api.order(orderId).totalAmount

            val payment = api.pay("pay-1", orderId, GOOD_CARD)
            assertEquals(PaymentStatus.APPROVED, payment.status)
            assertEquals(total, payment.amount)
            assertEquals("1111", payment.cardLast4)
            assertNull(payment.declineReason)

            assertEquals(OrderStatus.PAID, api.order(orderId).status)
            assertEquals(APPLE_STOCK - 2, demo.available(APPLE))
            assertEquals(0, demo.reserved(APPLE))
            val shipment = api.shipments(orderId).single()
            assertEquals(ShipmentStatus.READY, shipment.status)
            assertEquals(ADDRESS, shipment.shippingAddress)
            assertNull(shipment.trackingNo)
        }

    @Test
    fun declineIsNotAnErrorAndMemberCanPayAgain() =
        runTest {
            val orderId = demo.confirmedOrder(APPLE, 2)

            val noFunds = api.pay("pay-1", orderId, NO_FUNDS_CARD)
            assertEquals(PaymentStatus.DECLINED, noFunds.status)
            assertEquals(PaymentDeclineReason.INSUFFICIENT_FUNDS, noFunds.declineReason)
            val expired = api.pay("pay-2", orderId, EXPIRED_CARD)
            assertEquals(PaymentDeclineReason.CARD_EXPIRED, expired.declineReason)

            assertEquals(OrderStatus.AWAITING_PAYMENT, api.order(orderId).status)
            assertEquals(2, demo.reserved(APPLE))
            assertTrue(api.shipments(orderId).isEmpty())

            assertEquals(PaymentStatus.APPROVED, api.pay("pay-3", orderId, GOOD_CARD).status)
            assertEquals(
                listOf(PaymentStatus.DECLINED, PaymentStatus.DECLINED, PaymentStatus.APPROVED),
                api.payments(orderId).map { it.status },
            )
        }

    @Test
    fun orderIsApprovedAtMostOnce() =
        runTest {
            val orderId = demo.confirmedOrder()
            api.pay("pay-1", orderId, GOOD_CARD)
            assertApiError(ApiErrorCode.PAYMENT_NOT_ALLOWED) { api.pay("pay-2", orderId, GOOD_CARD) }
            assertEquals(1, api.payments(orderId).count { it.status == PaymentStatus.APPROVED })
            assertEquals(1, api.shipments(orderId).size)
        }

    @Test
    fun paymentIsRefusedAfterDeadlineEvenBeforeExpiry() =
        runTest {
            val orderId = demo.confirmedOrder()
            demo.advance(30 * MINUTE)
            assertEquals(PaymentStatus.DECLINED, api.pay("pay-1", orderId, NO_FUNDS_CARD).status)
            demo.advance(1)
            assertEquals(OrderStatus.AWAITING_PAYMENT, api.order(orderId).status)
            assertApiError(ApiErrorCode.PAYMENT_NOT_ALLOWED) { api.pay("pay-2", orderId, GOOD_CARD) }
            demo.advance(5 * MINUTE)
            assertEquals(OrderStatus.CANCELLED, api.order(orderId).status)
            assertApiError(ApiErrorCode.PAYMENT_NOT_ALLOWED) { api.pay("pay-3", orderId, GOOD_CARD) }
        }

    @Test
    fun paymentNeedsReservedOrderAndSixteenDigitCard() =
        runTest {
            api.setCartLine(APPLE, 1)
            val pending = api.placeOrder("order-1", ADDRESS)
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.pay("pay-1", pending.orderId, GOOD_CARD) }
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.pay("pay-1", "no-such-order", GOOD_CARD) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.pay("pay-1", pending.orderId, "4111") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.pay("pay-1", pending.orderId, "4111-1111-1111-1111") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.pay(" ", pending.orderId, GOOD_CARD) }
        }

    @Test
    fun sameKeyReturnsFirstResultAndDifferentRequestIsRefused() =
        runTest {
            val orderId = demo.confirmedOrder()
            val declined = api.pay("pay-1", orderId, NO_FUNDS_CARD)
            assertEquals(declined, api.pay("pay-1", orderId, "5555555555550000"))
            assertApiError(ApiErrorCode.IDEMPOTENCY_KEY_REUSED) { api.pay("pay-1", orderId, GOOD_CARD) }
            assertApiError(ApiErrorCode.IDEMPOTENCY_KEY_REUSED) { api.pay("pay-1", "other-order", NO_FUNDS_CARD) }

            val approved = api.pay("pay-2", orderId, GOOD_CARD)
            assertEquals(approved, api.pay("pay-2", orderId, GOOD_CARD))
            assertEquals(2, api.payments(orderId).size)
        }

    @Test
    fun onlyLastFourDigitsOfCardAreKept() =
        runTest {
            val orderId = demo.confirmedOrder()
            api.pay("pay-1", orderId, NO_FUNDS_CARD)
            api.pay("pay-2", orderId, GOOD_CARD)
            val stored = demo.storage.get(StorageKeys.DEMO_STATE).orEmpty()
            assertTrue(stored.contains("\"cardLast4\":\"1111\""))
            assertFalse(stored.contains(GOOD_CARD))
            assertFalse(stored.contains(NO_FUNDS_CARD))
            assertFalse(stored.contains("41111111"))
        }

    @Test
    fun shipmentGoesReadyShippedDeliveredAndOrderFollows() =
        runTest {
            val orderId = demo.confirmedOrder()
            api.pay("pay-1", orderId, GOOD_CARD)
            val shipmentId = api.shipments(orderId).single().shipmentId
            demo.user = DemoFixture.ADMIN

            assertApiError(ApiErrorCode.INVALID_SHIPMENT_STATE) { api.deliverShipment(shipmentId) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.shipShipment(shipmentId, "  ") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.shipShipment(shipmentId, "ab-1234") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.shipShipment(shipmentId, "1".repeat(31)) }

            demo.advance(MINUTE)
            val shipped = api.shipShipment(shipmentId, " 1234-5678 ")
            assertEquals(ShipmentStatus.SHIPPED, shipped.status)
            assertEquals("1234-5678", shipped.trackingNo)
            assertEquals(demo.now, shipped.shippedAtMillis)
            assertEquals(OrderStatus.SHIPPED, buyerOrder(orderId).status)
            assertApiError(ApiErrorCode.INVALID_SHIPMENT_STATE) { api.shipShipment(shipmentId, "9999") }

            demo.advance(MINUTE)
            val delivered = api.deliverShipment(shipmentId)
            assertEquals(ShipmentStatus.DELIVERED, delivered.status)
            assertEquals(demo.now, delivered.deliveredAtMillis)
            assertEquals(OrderStatus.DELIVERED, buyerOrder(orderId).status)
            assertApiError(ApiErrorCode.INVALID_SHIPMENT_STATE) { api.deliverShipment(shipmentId) }
            assertApiError(ApiErrorCode.SHIPMENT_NOT_FOUND) { api.shipShipment("no-such-shipment", "1") }
            assertApiError(ApiErrorCode.SHIPMENT_NOT_FOUND) { api.deliverShipment("no-such-shipment") }
        }

    private suspend fun buyerOrder(orderId: String): Order {
        val before = demo.user
        demo.user = DemoFixture.BUYER
        return api.order(orderId).also { demo.user = before }
    }

    @Test
    fun adminShipmentListShowsEveryMembersShipmentsNewestFirst() =
        runTest {
            val mine = demo.confirmedOrder(APPLE, 1, "order-1")
            api.pay("pay-1", mine, GOOD_CARD)
            demo.advance(MINUTE)
            demo.user = DemoFixture.OTHER
            val theirs = demo.confirmedOrder(APPLE, 1, "order-1")
            api.pay("pay-1", theirs, GOOD_CARD)

            demo.user = DemoFixture.ADMIN
            val all = api.adminShipments()
            assertEquals(listOf(theirs, mine), all.items.map { it.orderId })
            assertNull(all.nextCursor)
            val first = api.adminShipments(AdminShipmentQuery(size = 1))
            assertEquals(listOf(theirs), first.items.map { it.orderId })
            assertEquals(listOf(mine), api.adminShipments(AdminShipmentQuery(cursor = first.nextCursor, size = 1)).items.map { it.orderId })

            api.shipShipment(all.items.first().shipmentId, "1234")
            assertEquals(listOf(mine), api.adminShipments(AdminShipmentQuery(ShipmentStatus.READY)).items.map { it.orderId })
            assertEquals(listOf(theirs), api.adminShipments(AdminShipmentQuery(ShipmentStatus.SHIPPED)).items.map { it.orderId })
            assertTrue(api.adminShipments(AdminShipmentQuery(ShipmentStatus.DELIVERED)).items.isEmpty())

            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminShipments(AdminShipmentQuery(size = 0)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminShipments(AdminShipmentQuery(cursor = "12~P0001")) }
        }

    @Test
    fun stockTotalChangesOnlyByReceiptAndCommit() =
        runTest {
            suspend fun total() = demo.available(APPLE) + demo.reserved(APPLE)

            val cancelled = demo.confirmedOrder(APPLE, 3, "order-1")
            assertEquals(APPLE_STOCK, total())
            api.cancelOrder(cancelled)
            assertEquals(APPLE_STOCK, total())

            val paid = demo.confirmedOrder(APPLE, 4, "order-2")
            assertEquals(APPLE_STOCK, total())
            api.pay("pay-1", paid, NO_FUNDS_CARD)
            assertEquals(APPLE_STOCK, total())
            api.pay("pay-2", paid, GOOD_CARD)
            assertEquals(APPLE_STOCK - 4, total())

            demo.asAdmin { api.receiveStock("r-1", APPLE, 10) }
            assertEquals(APPLE_STOCK + 6, total())
        }
}
