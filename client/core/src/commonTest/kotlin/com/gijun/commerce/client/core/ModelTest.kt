package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.CartLine
import com.gijun.commerce.client.core.model.ExactMath
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.text.ErrorText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class ModelTest {
    @Test
    fun cartAmountIsSumOfUnitPriceTimesQuantity() {
        val cart = Cart(listOf(CartLine("P0001", "사과", 1_500, 3), CartLine("P0002", "배", 20_000, 2)))
        assertEquals(4_500, cart.lines.first().lineAmount)
        assertEquals(44_500, cart.itemsAmount)
        assertEquals(0, Cart().itemsAmount)
    }

    @Test
    fun exactMathThrowsOnOverflow() {
        assertEquals(6, ExactMath.multiply(2, 3))
        assertEquals(0, ExactMath.multiply(0, Long.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, ExactMath.add(Long.MAX_VALUE - 1, 1))
        assertFailsWith<ArithmeticException> { ExactMath.multiply(Long.MAX_VALUE, 2) }
        assertFailsWith<ArithmeticException> { ExactMath.multiply(Long.MIN_VALUE, -1) }
        assertFailsWith<ArithmeticException> { ExactMath.add(Long.MAX_VALUE, 1) }
        assertFailsWith<ArithmeticException> { CartLine("P0001", "사과", Long.MAX_VALUE, 2).lineAmount }
    }

    @Test
    fun wonGroupsDigitsByThree() {
        assertEquals("0원", Format.won(0))
        assertEquals("999원", Format.won(999))
        assertEquals("3,000원", Format.won(3_000))
        assertEquals("100,000,000,000원", Format.won(100_000_000_000))
        assertEquals("-1,234", Format.number(-1_234))
    }

    @Test
    fun errorTextPrefersServerMessageThenCodeThenUnknown() {
        assertEquals("서버가 준 문구", ErrorText.of(ApiException(ApiErrorCode.CART_EMPTY, "서버가 준 문구")))
        assertEquals("장바구니가 비어 있습니다", ErrorText.of(ApiException(ApiErrorCode.CART_EMPTY)))
        assertEquals(ErrorText.UNKNOWN, ErrorText.of(ApiException("SOMETHING_NEW", "")))
        assertEquals(ErrorText.UNKNOWN, ErrorText.of(IllegalStateException("boom")))
    }

    @Test
    fun loadTurnsFailureIntoMessage() =
        runTest {
            assertEquals(Load.Ready(1), Load.of { 1 })
            val failed = Load.of<Int> { throw ApiException(ApiErrorCode.PRODUCT_NOT_FOUND) }
            assertIs<Load.Failed>(failed)
            assertEquals("상품을 찾을 수 없습니다", failed.message)
        }
}
