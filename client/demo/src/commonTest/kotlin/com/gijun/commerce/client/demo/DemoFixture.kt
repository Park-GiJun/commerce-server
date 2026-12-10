package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.Product
import com.gijun.commerce.client.core.model.ProductQuery
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe

internal class DemoFixture(
    val storage: InMemoryKeyValueStore = InMemoryKeyValueStore(),
    var now: Long = START,
    var user: String? = BUYER,
) {
    val api = DemoCommerceApi(storage, { now }, DELAY, FixtureCatalog::state) { user }

    fun advance(millis: Long) {
        now += millis
    }

    suspend fun confirmedOrder(
        productId: String = APPLE,
        quantity: Long = 1,
        key: String = "order-1",
    ): String {
        api.setCartLine(productId, quantity)
        val placed = api.placeOrder(key, ADDRESS)
        advance(DELAY)
        return placed.orderId
    }

    suspend fun <T> asAdmin(block: suspend () -> T): T {
        val before = user
        user = ADMIN
        try {
            return block()
        } finally {
            user = before
        }
    }

    suspend fun available(productId: String): Long = asAdmin { api.stock(productId).availableQuantity }

    suspend fun reserved(productId: String): Long = asAdmin { api.stock(productId).reservedQuantity }

    companion object {
        const val START = 1_800_000_000_000L
        const val DELAY = 1_000L
        const val MINUTE = 60_000L
        const val BUYER = "buyer@example.com"
        const val OTHER = "other@example.com"
        const val ADMIN = DemoAccounts.ADMIN_EMAIL
        const val FOOD = "C0001"
        const val FRUIT = "C0002"
        const val APPLE_PEAR = "C0003"
        const val CITRUS = "C0004"
        const val CLOSED_LARGE = "C0020"
        const val CLOSED_LEAF = "C0022"
        const val APPLE = "P0001"
        const val APPLE_PRICE = 18_900L
        const val APPLE_STOCK = 40L
        const val PEAR = "P0002"
        const val PEAR_PRICE = 34_000L
        const val SOLD_OUT = "P0004"
        const val SLIM_KEYBOARD = "P0013"
        const val SLIM_KEYBOARD_STOCK = 3L
        const val DRAFT = "P0015"
        const val IN_CLOSED_CATEGORY = "P0017"
        const val PUBLISHED_COUNT = 31
        const val GOOD_CARD = "4111111111111111"
        const val NO_FUNDS_CARD = "4111111111110000"
        const val EXPIRED_CARD = "4111111111119999"
        val ADDRESS = ShippingAddress("홍길동", "010-0000-0000", "서울시 어딘가 1")
    }
}

internal suspend fun assertApiError(
    code: ApiErrorCode,
    block: suspend () -> Unit,
) {
    val error = shouldThrow<ApiException> { block() }
    withClue(error.code) { error.errorCode shouldBe code }
}

internal suspend fun assertStatusError(
    status: Int,
    block: suspend () -> Unit,
) {
    val error = shouldThrow<ApiException> { block() }
    withClue(error.code) { error.httpStatus shouldBe status }
}

internal suspend fun DemoCommerceApi.allProducts(categoryId: String? = null): List<Product> {
    val found = mutableListOf<Product>()
    var cursor: String? = null
    do {
        val page = products(ProductQuery(categoryId = categoryId, size = CommerceRules.PAGE_SIZE_MAX, cursor = cursor))
        found += page.items
        cursor = page.nextCursor
    } while (cursor != null)
    return found.sortedBy { it.productId }
}
