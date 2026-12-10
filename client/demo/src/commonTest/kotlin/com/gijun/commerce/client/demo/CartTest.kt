package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PRICE
import com.gijun.commerce.client.demo.DemoFixture.Companion.DRAFT
import com.gijun.commerce.client.demo.DemoFixture.Companion.OTHER
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR_PRICE
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class CartTest : FunSpec() {
    private val demo = DemoFixture()
    private val api = demo.api

    init {
        isolationMode = IsolationMode.InstancePerRoot

        test("수량은 1~99개다") {
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.setCartLine(APPLE, 0) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.setCartLine(APPLE, 100) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.setCartLine(APPLE, -1) }
            api.cart().lines.isEmpty() shouldBe true
            api.setCartLine(APPLE, 1).lines.single().quantity shouldBe 1
            api.setCartLine(APPLE, 99).lines.single().quantity shouldBe 99
        }

        test("상품마다 줄이 하나이고 다시 담으면 수량을 그 값으로 정한다") {
            api.setCartLine(APPLE, 2)
            api.setCartLine(PEAR, 1)
            val cart = api.setCartLine(APPLE, 5)
            cart.lines.map { it.productId } shouldBe listOf(APPLE, PEAR)
            cart.lines.first().quantity shouldBe 5
            cart.lines.first().unitPrice shouldBe APPLE_PRICE
            cart.lines.first().lineAmount shouldBe APPLE_PRICE * 5
            cart.itemsAmount shouldBe APPLE_PRICE * 5 + PEAR_PRICE
            api.cart() shouldBe cart
        }

        test("스물한 번째 줄은 거절되지만 있던 줄은 바꿀 수 있다") {
            val twentyOne = api.allProducts().map { it.productId }.take(21)
            twentyOne.size shouldBe 21
            twentyOne.take(20).forEach { api.setCartLine(it, 1) }
            api.cart().lines.size shouldBe 20

            assertApiError(ApiErrorCode.CART_LINE_LIMIT) { api.setCartLine(twentyOne.last(), 1) }
            api.cart().lines.size shouldBe 20
            api.setCartLine(twentyOne.first(), 3).lines.first { it.productId == twentyOne.first() }.quantity shouldBe 3

            api.removeCartLine(twentyOne.first())
            api.setCartLine(twentyOne.last(), 1).lines.size shouldBe 20
        }

        test("공개된 상품만 담긴다") {
            assertStatusError(ApiException.NOT_FOUND) { api.setCartLine(DRAFT, 1) }
            assertStatusError(ApiException.NOT_FOUND) { api.setCartLine("P9999", 1) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.setCartLine("nope", 1) }
        }

        test("지우면 줄이 없어지고 없는 줄은 그냥 넘어간다") {
            api.setCartLine(APPLE, 2)
            api.removeCartLine(APPLE)
            api.removeCartLine(APPLE)
            api.cart().lines.isEmpty() shouldBe true
        }

        test("장바구니는 회원마다 따로이고 로그인이 필요하다") {
            api.setCartLine(APPLE, 2)
            demo.user = OTHER
            api.cart().lines.isEmpty() shouldBe true
            api.setCartLine(PEAR, 1)
            demo.user = DemoFixture.BUYER
            api.cart().lines.map { it.productId } shouldBe listOf(APPLE)

            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.cart() }
            assertStatusError(ApiException.UNAUTHORIZED) { api.setCartLine(APPLE, 1) }
            assertStatusError(ApiException.UNAUTHORIZED) { api.removeCartLine(APPLE) }
        }
    }
}
