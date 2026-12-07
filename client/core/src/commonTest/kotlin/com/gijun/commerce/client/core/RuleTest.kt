package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.CartLine
import com.gijun.commerce.client.core.rule.CardNumber
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.rule.PaymentWindow
import com.gijun.commerce.client.core.text.ErrorText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuleTest {
    @Test
    fun shippingIsFreeFromFiftyThousandWon() {
        assertEquals(3_000, OrderAmounts.shippingFee(0))
        assertEquals(3_000, OrderAmounts.shippingFee(49_999))
        assertEquals(0, OrderAmounts.shippingFee(50_000))
        assertEquals(0, OrderAmounts.shippingFee(50_001))
    }

    @Test
    fun totalIsItemsPlusShippingFee() {
        val below = OrderAmounts.of(Cart(listOf(CartLine("P0001", "사과", 1_500, 3), CartLine("P0002", "배", 20_000, 2))))
        assertEquals(OrderAmounts(44_500, 3_000, 47_500), below)

        val free = OrderAmounts.of(listOf(OrderAmounts.lineAmount(25_000, 2)))
        assertEquals(OrderAmounts(50_000, 0, 50_000), free)
    }

    @Test
    fun amountOverLimitOrOverflowIsNotAccepted() {
        assertTrue(OrderAmounts.of(listOf(CommerceRules.ORDER_AMOUNT_LIMIT)).withinLimit)
        assertFalse(OrderAmounts.of(listOf(CommerceRules.ORDER_AMOUNT_LIMIT + 1)).withinLimit)
        assertFailsWith<ArithmeticException> { OrderAmounts.lineAmount(Long.MAX_VALUE, 2) }
        assertFailsWith<ArithmeticException> { OrderAmounts.of(listOf(Long.MAX_VALUE, 1)) }
    }

    @Test
    fun cartQuantityIsOneToNinetyNineAndLinesUpToTwenty() {
        assertFalse(CartRules.isQuantity(0))
        assertTrue(CartRules.isQuantity(1))
        assertTrue(CartRules.isQuantity(99))
        assertFalse(CartRules.isQuantity(100))
        assertFalse(CartRules.isQuantity(-1))
        assertTrue(CartRules.canAddLine(19))
        assertFalse(CartRules.canAddLine(20))
    }

    @Test
    fun paymentWindowIsThirtyMinutesAndExpiresAfterFiveMoreMinutes() {
        val reservedAt = 1_000_000L
        val deadline = PaymentWindow.deadline(reservedAt)
        assertEquals(reservedAt + 30 * 60_000, deadline)

        assertTrue(PaymentWindow.isOpen(deadline, deadline))
        assertFalse(PaymentWindow.isOpen(deadline + 1, deadline))
        assertEquals(60_000, PaymentWindow.remainingMillis(deadline - 60_000, deadline))
        assertEquals(0, PaymentWindow.remainingMillis(deadline + 1, deadline))

        assertFalse(PaymentWindow.isExpired(deadline + 5 * 60_000, deadline))
        assertTrue(PaymentWindow.isExpired(deadline + 5 * 60_000 + 1, deadline))
    }

    @Test
    fun cardNumberIsSixteenDigits() {
        assertTrue(CardNumber.isValid("4111111111111111"))
        assertFalse(CardNumber.isValid("411111111111111"))
        assertFalse(CardNumber.isValid("41111111111111112"))
        assertFalse(CardNumber.isValid("4111-1111-1111-11"))
        assertFalse(CardNumber.isValid("411111111111111a"))
        assertFalse(CardNumber.isValid(""))
        assertEquals("9999", CardNumber.last4("4111111111119999"))
    }

    @Test
    fun statusOnlyErrorKeepsItsStatusAndReadsAsText() {
        val unauthorized = ApiException.ofStatus(ApiException.UNAUTHORIZED)
        assertEquals(401, unauthorized.httpStatus)
        assertNull(unauthorized.errorCode)
        assertEquals("로그인이 필요합니다", ErrorText.of(unauthorized))
        assertEquals("관리자만 할 수 있습니다", ErrorText.of(ApiException.ofStatus(ApiException.FORBIDDEN)))
        assertEquals("직접 준 문구", ErrorText.of(ApiException.ofStatus(ApiException.UNPROCESSABLE, "직접 준 문구")))
        assertEquals(ErrorText.UNKNOWN, ErrorText.of(ApiException.ofStatus(418)))
        assertNull(ApiException("CART_EMPTY", "").httpStatus)
    }
}
