package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentDeclineReason
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.OrderLine
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.model.Shortage
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.OrderListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.AddressProblem
import com.gijun.commerce.client.core.rule.AddressRules
import com.gijun.commerce.client.core.rule.OrderProgress
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.PaymentWindow
import com.gijun.commerce.client.core.rule.StepState
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.PaymentText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class OrderFlowTest {
    private val address = ShippingAddress("홍길동", "010-0000-0000", "서울시 어딘가 1")

    private fun order(
        status: OrderStatus,
        deadline: Long? = null,
        rejectReason: ReservationRejectReason? = null,
        cancelReason: CancelReason? = null,
        lineNames: List<String> = listOf("부사 사과 3kg"),
    ): Order =
        Order(
            orderId = ORDER_ID,
            status = status,
            itemsAmount = 18_900,
            shippingFee = 3_000,
            totalAmount = 21_900,
            placedAtMillis = NOW,
            lines = lineNames.mapIndexed { index, name -> OrderLine(index + 1, "P000${index + 1}", name, 18_900, 1, 18_900) },
            shippingAddress = address,
            paymentDeadlineMillis = deadline,
            rejectReason = rejectReason,
            cancelReason = cancelReason,
        )

    @Test
    fun orderAndCheckoutRoutesParseAndRequireLogin() {
        assertEquals(Route.Checkout, Route.parse("/checkout"))
        assertEquals(Route.Order(ORDER_ID), Route.parse(Route.orderUrl(ORDER_ID)))
        assertEquals(Route.NotFound("/orders/1"), Route.parse("/orders/1"))
        assertTrue(Route.Checkout.requiresLogin)
        assertTrue(Route.Order(ORDER_ID).requiresLogin)
        assertTrue(MenuItem.ORDERS.isActive(Route.Order(ORDER_ID)))
        assertTrue(MenuItem.CART.isActive(Route.Checkout))
    }

    @Test
    fun orderListAddressCarriesStatusFilter() {
        assertEquals("/orders", OrderListParams().toUrl())
        assertEquals("/orders?status=AWAITING_PAYMENT", OrderListParams(OrderStatus.AWAITING_PAYMENT).toUrl())
        assertEquals(OrderListParams(OrderStatus.PAID), OrderListParams.parse("?status=PAID"))
        assertEquals(OrderListParams(), OrderListParams.parse("?status=nothing"))
        assertEquals(OrderListParams(), OrderListParams.parse(""))
        assertEquals(OrderStatus.entries.toSet(), OrderListParams.FILTERS.toSet())
    }

    @Test
    fun paymentIsAllowedOnlyWhileAwaitingAndBeforeDeadline() {
        val waiting = order(OrderStatus.AWAITING_PAYMENT, deadline = NOW)
        assertTrue(OrderRules.canPay(waiting, NOW))
        assertFalse(OrderRules.isOverdue(waiting, NOW))
        assertFalse(OrderRules.canPay(waiting, NOW + 1))
        assertTrue(OrderRules.isOverdue(waiting, NOW + 1))
        assertFalse(OrderRules.canPay(order(OrderStatus.PAID, deadline = NOW), NOW))
        assertFalse(OrderRules.canPay(order(OrderStatus.PENDING), NOW))
        assertFalse(OrderRules.isOverdue(order(OrderStatus.CANCELLED, deadline = NOW), NOW + 1))
    }

    @Test
    fun cancelIsOnlyBeforePaymentAndShipmentOnlyAfter() {
        assertEquals(listOf(OrderStatus.AWAITING_PAYMENT), OrderStatus.entries.filter { OrderRules.canCancel(it) })
        assertEquals(listOf(OrderStatus.PENDING), OrderStatus.entries.filter { OrderRules.isSettling(it) })
        assertEquals(
            listOf(OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DELIVERED),
            OrderStatus.entries.filter { OrderRules.hasShipment(it) },
        )
    }

    @Test
    fun progressFollowsTheStateDiagram() {
        assertEquals(
            listOf(StepState.DONE, StepState.CURRENT, StepState.TODO, StepState.TODO, StepState.TODO),
            OrderProgress.steps(OrderStatus.AWAITING_PAYMENT).map { it.state },
        )
        assertEquals(StepState.CURRENT, OrderProgress.steps(OrderStatus.PENDING).first().state)
        assertTrue(OrderProgress.steps(OrderStatus.DELIVERED).all { it.state == StepState.DONE })
        assertEquals(
            listOf(OrderStatus.PENDING to StepState.DONE, OrderStatus.REJECTED to StepState.STOPPED),
            OrderProgress.steps(OrderStatus.REJECTED).map { it.at to it.state },
        )
        assertEquals(
            listOf(OrderStatus.PENDING, OrderStatus.AWAITING_PAYMENT, OrderStatus.CANCELLED),
            OrderProgress.steps(OrderStatus.CANCELLED).map { it.at },
        )
        assertEquals(
            listOf(StepState.DONE, StepState.CURRENT, StepState.TODO),
            OrderProgress.along(ShipmentStatus.entries, ShipmentStatus.SHIPPED).map { it.state },
        )
    }

    @Test
    fun countdownRoundsUpToTheSecondAndStopsAtZero() {
        assertEquals("30:00", Format.countdown(PaymentWindow.WINDOW_MILLIS))
        assertEquals("30:00", Format.countdown(PaymentWindow.WINDOW_MILLIS - 1))
        assertEquals("29:59", Format.countdown(PaymentWindow.WINDOW_MILLIS - 1_000))
        assertEquals("00:01", Format.countdown(1))
        assertEquals("00:00", Format.countdown(0))
        assertEquals("00:00", Format.countdown(-5_000))
    }

    @Test
    fun everyStatusAndReasonHasWordsOfItsOwn() {
        assertEquals(OrderStatus.entries.size, OrderStatus.entries.map { OrderText.status(it) }.toSet().size)
        assertEquals("주문 접수", OrderText.step(OrderStatus.PENDING))
        val rejected = OrderText.note(order(OrderStatus.REJECTED, rejectReason = ReservationRejectReason.OUT_OF_STOCK), NOW)
        assertTrue(rejected.detail.endsWith(OrderText.CART_KEPT))
        assertNotEquals(
            rejected.headline,
            OrderText.note(order(OrderStatus.REJECTED, rejectReason = ReservationRejectReason.UNKNOWN_PRODUCT), NOW).headline,
        )
        assertNotEquals(
            OrderText.note(order(OrderStatus.CANCELLED, cancelReason = CancelReason.USER_REQUESTED), NOW).headline,
            OrderText.note(order(OrderStatus.CANCELLED, cancelReason = CancelReason.PAYMENT_EXPIRED), NOW).headline,
        )
        val waiting = order(OrderStatus.AWAITING_PAYMENT, deadline = NOW)
        assertNotEquals(OrderText.note(waiting, NOW).headline, OrderText.note(waiting, NOW + 1).headline)
        assertNotEquals(
            PaymentText.declined(PaymentDeclineReason.INSUFFICIENT_FUNDS),
            PaymentText.declined(PaymentDeclineReason.CARD_EXPIRED),
        )
        assertEquals("•••• 1234", PaymentText.card("1234"))
    }

    @Test
    fun linesSummaryNamesTheFirstLineAndCountsTheRest() {
        assertEquals("부사 사과 3kg", OrderText.linesSummary(order(OrderStatus.PAID)))
        assertEquals(
            "부사 사과 3kg 외 2건",
            OrderText.linesSummary(order(OrderStatus.PAID, lineNames = listOf("부사 사과 3kg", "신고 배 5kg", "한라봉 3kg"))),
        )
    }

    @Test
    fun addressNeedsAllThreeFieldsAfterTrim() {
        assertTrue(AddressRules.problems(address).isEmpty())
        assertEquals(
            mapOf(
                AddressField.RECIPIENT_NAME to AddressProblem.MISSING,
                AddressField.RECIPIENT_PHONE to AddressProblem.INVALID,
                AddressField.ADDRESS to AddressProblem.MISSING,
            ),
            AddressRules.problems(ShippingAddress("  ", "010", "")),
        )
        assertEquals(address, AddressRules.trimmed(ShippingAddress(" 홍길동 ", " 010-0000-0000", "서울시 어딘가 1 ")))
    }

    @Test
    fun addressFollowsLengthAndPhoneFormat() {
        fun problems(
            name: String = address.recipientName,
            phone: String = address.recipientPhone,
            where: String = address.address,
        ) = AddressRules.problems(ShippingAddress(name, phone, where))

        assertTrue(problems(name = "가".repeat(50)).isEmpty())
        assertEquals(mapOf(AddressField.RECIPIENT_NAME to AddressProblem.INVALID), problems(name = "가".repeat(51)))
        assertTrue(problems(name = " " + "가".repeat(50) + " ").isEmpty())
        assertTrue(problems(where = "가".repeat(200)).isEmpty())
        assertEquals(mapOf(AddressField.ADDRESS to AddressProblem.INVALID), problems(where = "가".repeat(201)))
        listOf("021234567", "010-0000-0000", "0101234567890").forEach { assertTrue(problems(phone = it).isEmpty(), it) }
        listOf("02123456", "010-0000-00000", "010 0000 0000", "+821000000000", "010-abcd-0000").forEach {
            assertEquals(mapOf(AddressField.RECIPIENT_PHONE to AddressProblem.INVALID), problems(phone = it), it)
        }
        AddressField.entries.forEach { field ->
            assertNotEquals(CheckoutText.problem(field, AddressProblem.MISSING), CheckoutText.problem(field, AddressProblem.INVALID))
        }
        assertEquals(13, CheckoutText.maxLength(AddressField.RECIPIENT_PHONE))
    }

    @Test
    fun lateApprovalIsCancelledOrderWithApprovedPayment() {
        fun payment(status: PaymentStatus) = Payment("p", ORDER_ID, 1_000, status, "1234", NOW)
        val approved = listOf(payment(PaymentStatus.DECLINED), payment(PaymentStatus.APPROVED))
        assertTrue(OrderRules.isLateApproval(OrderStatus.CANCELLED, approved))
        assertFalse(OrderRules.isLateApproval(OrderStatus.CANCELLED, listOf(payment(PaymentStatus.DECLINED))))
        assertFalse(OrderRules.isLateApproval(OrderStatus.CANCELLED, emptyList()))
        assertFalse(OrderRules.isLateApproval(OrderStatus.PAID, approved))
        assertTrue(PaymentText.lateApproval.headline.contains("취소된 뒤"))
        assertTrue(PaymentText.lateApproval.detail.contains("환불"))
    }

    @Test
    fun shortageTextTellsRequestedAndAvailable() {
        val short = OrderText.shortage(Shortage("P0013", 5, 3), ReservationRejectReason.OUT_OF_STOCK)
        assertTrue(short.contains("5개") && short.contains("3개"), short)
        assertTrue(OrderText.shortage(Shortage("P0004", 1, 0), ReservationRejectReason.OUT_OF_STOCK).contains("재고가 없"))
        assertFalse(OrderText.shortage(Shortage("P0099", 1, 0), ReservationRejectReason.UNKNOWN_PRODUCT).contains("재고"))
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
        const val ORDER_ID = "00000000-0000-4000-8000-000000000001"
    }
}
