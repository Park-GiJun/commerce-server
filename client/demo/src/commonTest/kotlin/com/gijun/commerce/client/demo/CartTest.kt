package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PRICE
import com.gijun.commerce.client.demo.DemoFixture.Companion.DRAFT
import com.gijun.commerce.client.demo.DemoFixture.Companion.OTHER
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR_PRICE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CartTest {
    private val demo = DemoFixture()
    private val api = demo.api

    @Test
    fun quantityIsOneToNinetyNine() =
        runTest {
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.setCartLine(APPLE, 0) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.setCartLine(APPLE, 100) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.setCartLine(APPLE, -1) }
            assertTrue(api.cart().lines.isEmpty())
            assertEquals(1, api.setCartLine(APPLE, 1).lines.single().quantity)
            assertEquals(99, api.setCartLine(APPLE, 99).lines.single().quantity)
        }

    @Test
    fun oneLinePerProductAndPutSetsQuantity() =
        runTest {
            api.setCartLine(APPLE, 2)
            api.setCartLine(PEAR, 1)
            val cart = api.setCartLine(APPLE, 5)
            assertEquals(listOf(APPLE, PEAR), cart.lines.map { it.productId })
            assertEquals(5, cart.lines.first().quantity)
            assertEquals(APPLE_PRICE, cart.lines.first().unitPrice)
            assertEquals(APPLE_PRICE * 5, cart.lines.first().lineAmount)
            assertEquals(APPLE_PRICE * 5 + PEAR_PRICE, cart.itemsAmount)
            assertEquals(cart, api.cart())
        }

    @Test
    fun twentyFirstLineIsRefusedButExistingLineStillChanges() =
        runTest {
            val twentyOne = api.allProducts().map { it.productId }.take(21)
            assertEquals(21, twentyOne.size)
            twentyOne.take(20).forEach { api.setCartLine(it, 1) }
            assertEquals(20, api.cart().lines.size)

            assertApiError(ApiErrorCode.CART_LINE_LIMIT) { api.setCartLine(twentyOne.last(), 1) }
            assertEquals(20, api.cart().lines.size)
            assertEquals(3, api.setCartLine(twentyOne.first(), 3).lines.first { it.productId == twentyOne.first() }.quantity)

            api.removeCartLine(twentyOne.first())
            assertEquals(20, api.setCartLine(twentyOne.last(), 1).lines.size)
        }

    @Test
    fun onlyPublishedProductGoesIn() =
        runTest {
            assertStatusError(ApiException.NOT_FOUND) { api.setCartLine(DRAFT, 1) }
            assertStatusError(ApiException.NOT_FOUND) { api.setCartLine("P9999", 1) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.setCartLine("nope", 1) }
        }

    @Test
    fun removeDeletesLineAndIgnoresMissingOne() =
        runTest {
            api.setCartLine(APPLE, 2)
            api.removeCartLine(APPLE)
            api.removeCartLine(APPLE)
            assertTrue(api.cart().lines.isEmpty())
        }

    @Test
    fun cartBelongsToOneMemberAndNeedsLogin() =
        runTest {
            api.setCartLine(APPLE, 2)
            demo.user = OTHER
            assertTrue(api.cart().lines.isEmpty())
            api.setCartLine(PEAR, 1)
            demo.user = DemoFixture.BUYER
            assertEquals(listOf(APPLE), api.cart().lines.map { it.productId })

            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.cart() }
            assertStatusError(ApiException.UNAUTHORIZED) { api.setCartLine(APPLE, 1) }
            assertStatusError(ApiException.UNAUTHORIZED) { api.removeCartLine(APPLE) }
        }
}
