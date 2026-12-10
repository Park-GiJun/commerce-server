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
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class RuleTest :
    FunSpec({
        test("5만 원부터 배송비가 없다") {
            OrderAmounts.shippingFee(0) shouldBe 3_000
            OrderAmounts.shippingFee(49_999) shouldBe 3_000
            OrderAmounts.shippingFee(50_000) shouldBe 0
            OrderAmounts.shippingFee(50_001) shouldBe 0
        }

        test("결제 금액은 상품 금액 + 배송비다") {
            val below = OrderAmounts.of(Cart(listOf(CartLine("P0001", "사과", 1_500, 3), CartLine("P0002", "배", 20_000, 2))))
            below shouldBe OrderAmounts(44_500, 3_000, 47_500)

            val free = OrderAmounts.of(listOf(OrderAmounts.lineAmount(25_000, 2)))
            free shouldBe OrderAmounts(50_000, 0, 50_000)
        }

        test("한도를 넘거나 넘침이 나는 금액은 받지 않는다") {
            OrderAmounts.of(listOf(CommerceRules.ORDER_AMOUNT_LIMIT)).withinLimit shouldBe true
            OrderAmounts.of(listOf(CommerceRules.ORDER_AMOUNT_LIMIT + 1)).withinLimit shouldBe false
            shouldThrow<ArithmeticException> { OrderAmounts.lineAmount(Long.MAX_VALUE, 2) }
            shouldThrow<ArithmeticException> { OrderAmounts.of(listOf(Long.MAX_VALUE, 1)) }
        }

        test("장바구니 수량은 1~99개이고 줄은 20개까지다") {
            CartRules.isQuantity(0) shouldBe false
            CartRules.isQuantity(1) shouldBe true
            CartRules.isQuantity(99) shouldBe true
            CartRules.isQuantity(100) shouldBe false
            CartRules.isQuantity(-1) shouldBe false
            CartRules.canAddLine(19) shouldBe true
            CartRules.canAddLine(20) shouldBe false
        }

        test("결제 시한은 30분이고 5분 더 지나면 만료된다") {
            val reservedAt = 1_000_000L
            val deadline = PaymentWindow.deadline(reservedAt)
            deadline shouldBe reservedAt + 30 * 60_000

            PaymentWindow.isOpen(deadline, deadline) shouldBe true
            PaymentWindow.isOpen(deadline + 1, deadline) shouldBe false
            PaymentWindow.remainingMillis(deadline - 60_000, deadline) shouldBe 60_000
            PaymentWindow.remainingMillis(deadline + 1, deadline) shouldBe 0

            PaymentWindow.isExpired(deadline + 5 * 60_000, deadline) shouldBe false
            PaymentWindow.isExpired(deadline + 5 * 60_000 + 1, deadline) shouldBe true
        }

        test("카드 번호는 숫자 16자리다") {
            CardNumber.isValid("4111111111111111") shouldBe true
            CardNumber.isValid("411111111111111") shouldBe false
            CardNumber.isValid("41111111111111112") shouldBe false
            CardNumber.isValid("4111-1111-1111-11") shouldBe false
            CardNumber.isValid("411111111111111a") shouldBe false
            CardNumber.isValid("") shouldBe false
            CardNumber.last4("4111111111119999") shouldBe "9999"
        }

        test("status 만 있는 오류는 status 를 남기고 문구로 읽힌다") {
            val unauthorized = ApiException.ofStatus(ApiException.UNAUTHORIZED)
            unauthorized.httpStatus shouldBe 401
            unauthorized.errorCode shouldBe null
            ErrorText.of(unauthorized) shouldBe "로그인이 필요합니다"
            ErrorText.of(ApiException.ofStatus(ApiException.FORBIDDEN)) shouldBe "관리자만 할 수 있습니다"
            ErrorText.of(ApiException.ofStatus(ApiException.UNPROCESSABLE, "직접 준 문구")) shouldBe "직접 준 문구"
            ErrorText.of(ApiException.ofStatus(418)) shouldBe ErrorText.UNKNOWN
            ApiException("CART_EMPTY", "").httpStatus shouldBe null
        }
    })
