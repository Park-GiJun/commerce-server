package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DemoCommerceApiTest {
    private val api = DemoCommerceApi()

    @Test
    fun startsEmpty() =
        runTest {
            assertTrue(api.categories().isEmpty())
            assertTrue(api.products().isEmpty())
            assertTrue(api.products("C0001").isEmpty())
            assertTrue(api.cart().lines.isEmpty())
            assertTrue(api.orders().isEmpty())
        }

    @Test
    fun unknownProductIsNotFound() =
        runTest {
            val error = assertFailsWith<ApiException> { api.product("P0001") }
            assertEquals(ApiErrorCode.PRODUCT_NOT_FOUND, error.errorCode)
        }
}
