package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.core.model.Cart
import com.gijun.commerce.client.core.model.CartLine
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.rule.CartRules
import com.gijun.commerce.client.core.rule.OrderAmounts
import com.gijun.commerce.client.core.rule.OrderPhase
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.OrderTone
import com.gijun.commerce.client.core.rule.PaymentWindow
import com.gijun.commerce.client.core.rule.SettlingWait
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.PaymentText
import com.gijun.commerce.client.core.text.SalesText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class PurchaseFlowTest : FunSpec() {
    private fun order(
        status: OrderStatus,
        deadline: Long? = null,
        cancelReason: CancelReason? = null,
    ): Order =
        Order(
            orderId = "0f8fad5b-d9cb-469f-a165-70867728950e",
            status = status,
            itemsAmount = 18_900,
            shippingFee = 3_000,
            totalAmount = 21_900,
            placedAtMillis = NOW,
            lines = emptyList(),
            shippingAddress = ShippingAddress("홍길동", "010-0000-0000", "서울시 어딘가 1"),
            paymentDeadlineMillis = deadline,
            cancelReason = cancelReason,
        )

    private val cart =
        Cart(
            listOf(
                CartLine("P0001", "키보드", 30_000, 1),
                CartLine("P0002", "마우스", 10_000, 2),
            ),
        )

    init {
        test("재고 확인을 오래 기다리면 조회 간격이 늘고 안내가 바뀐다") {
            SettlingWait.isSlow(0) shouldBe false
            SettlingWait.isSlow(SettlingWait.SLOW_AFTER_MILLIS - 1) shouldBe false
            SettlingWait.isSlow(SettlingWait.SLOW_AFTER_MILLIS) shouldBe true
            SettlingWait.pollMillis(0) shouldBe SettlingWait.POLL_MILLIS
            SettlingWait.pollMillis(SettlingWait.SLOW_AFTER_MILLIS) shouldBe SettlingWait.SLOW_POLL_MILLIS
            (SettlingWait.SLOW_POLL_MILLIS > SettlingWait.POLL_MILLIS) shouldBe true
            val pending = order(OrderStatus.PENDING)
            OrderText.note(pending, NOW, SettlingWait.SLOW_AFTER_MILLIS) shouldNotBe OrderText.note(pending, NOW)
            OrderText.note(pending, NOW, SettlingWait.SLOW_AFTER_MILLIS - 1) shouldBe OrderText.note(pending, NOW)
            val paid = order(OrderStatus.PAID)
            OrderText.note(paid, NOW, SettlingWait.SLOW_AFTER_MILLIS) shouldBe OrderText.note(paid, NOW)
        }

        test("주문의 국면은 시한 지난 결제 대기와 회원 취소와 만료를 가른다") {
            val waiting = order(OrderStatus.AWAITING_PAYMENT, deadline = NOW)
            OrderRules.phase(waiting, NOW) shouldBe OrderPhase.AWAITING_PAYMENT
            OrderRules.phase(waiting, NOW + 1) shouldBe OrderPhase.OVERDUE
            OrderRules.phase(order(OrderStatus.CANCELLED, cancelReason = CancelReason.USER_REQUESTED), NOW) shouldBe OrderPhase.CANCELLED
            OrderRules.phase(order(OrderStatus.CANCELLED), NOW) shouldBe OrderPhase.CANCELLED
            OrderRules.phase(order(OrderStatus.CANCELLED, cancelReason = CancelReason.PAYMENT_EXPIRED), NOW) shouldBe OrderPhase.EXPIRED
            OrderRules.phase(order(OrderStatus.PENDING), NOW) shouldBe OrderPhase.SETTLING
            OrderRules.phase(order(OrderStatus.REJECTED), NOW) shouldBe OrderPhase.REJECTED
            OrderRules.phase(order(OrderStatus.PAID), NOW) shouldBe OrderPhase.PAID
            OrderRules.phase(order(OrderStatus.SHIPPED), NOW) shouldBe OrderPhase.SHIPPED
            OrderRules.phase(order(OrderStatus.DELIVERED), NOW) shouldBe OrderPhase.DELIVERED
        }

        test("국면마다 배지 문구가 다르고 톤은 국면이 정한다") {
            OrderPhase.entries.map { OrderText.badge(it) }.toSet().size shouldBe OrderPhase.entries.size
            OrderPhase.AWAITING_PAYMENT.tone shouldBe OrderTone.WARNING
            OrderPhase.OVERDUE.tone shouldBe OrderTone.DANGER
            OrderPhase.REJECTED.tone shouldBe OrderTone.DANGER
            OrderPhase.CANCELLED.tone shouldBe OrderTone.NEUTRAL
            OrderPhase.EXPIRED.tone shouldBe OrderTone.NEUTRAL
            OrderPhase.DELIVERED.tone shouldBe OrderTone.SUCCESS
        }

        test("남은 결제 시간이 기준 아래면 급하다") {
            val deadline = NOW + PaymentWindow.WINDOW_MILLIS
            PaymentWindow.isUrgent(NOW, deadline) shouldBe false
            PaymentWindow.isUrgent(deadline - PaymentWindow.URGENT_MILLIS - 1, deadline) shouldBe false
            PaymentWindow.isUrgent(deadline - PaymentWindow.URGENT_MILLIS, deadline) shouldBe true
            PaymentWindow.isUrgent(deadline, deadline) shouldBe true
            PaymentWindow.isUrgent(deadline + 1, deadline) shouldBe false
        }

        test("남은 분은 올림하고 시한이 지나면 0 이다") {
            val deadline = NOW + PaymentWindow.WINDOW_MILLIS
            PaymentWindow.remainingMinutes(NOW, deadline) shouldBe CommerceRules.PAYMENT_WINDOW_MINUTES
            PaymentWindow.remainingMinutes(NOW + 1, deadline) shouldBe CommerceRules.PAYMENT_WINDOW_MINUTES
            PaymentWindow.remainingMinutes(deadline - 60_000, deadline) shouldBe 1
            PaymentWindow.remainingMinutes(deadline - 1, deadline) shouldBe 1
            PaymentWindow.remainingMinutes(deadline, deadline) shouldBe 0
            PaymentWindow.remainingMinutes(deadline + 1, deadline) shouldBe 0
            PaymentText.payWithin(deadline - 90_000, deadline) shouldBe "2분 안에 결제해 주세요"
        }

        test("만료를 다시 물을 때는 시한에 유예까지 지난 결제 대기다") {
            val waiting = order(OrderStatus.AWAITING_PAYMENT, deadline = NOW)
            OrderRules.isExpiryDue(waiting, NOW + PaymentWindow.GRACE_MILLIS) shouldBe false
            OrderRules.isExpiryDue(waiting, NOW + PaymentWindow.GRACE_MILLIS + 1) shouldBe true
            OrderRules.isExpiryDue(order(OrderStatus.PAID, deadline = NOW), NOW + PaymentWindow.GRACE_MILLIS + 1) shouldBe false
            OrderRules.isExpiryDue(order(OrderStatus.PENDING), NOW) shouldBe false
        }

        test("바꾸려는 수량을 장바구니에 먼저 얹고 범위 밖의 값은 버린다") {
            CartRules.withQuantities(cart, emptyMap()) shouldBe cart
            val shown = CartRules.withQuantities(cart, mapOf("P0002" to 5L, "P0009" to 3L))
            shown.lines.map { it.quantity } shouldBe listOf(1L, 5L)
            shown.itemsAmount shouldBe 80_000
            CartRules.withQuantities(cart, mapOf("P0001" to 0L, "P0002" to CommerceRules.CART_QUANTITY_MAX + 1)) shouldBe cart
        }

        test("뺀 줄은 장바구니에서 사라지고 수량은 상품으로 찾는다") {
            CartRules.without(cart, "P0001").lines.map { it.productId } shouldBe listOf("P0002")
            CartRules.without(cart, "P0009") shouldBe cart
            CartRules.quantityOf(cart, "P0002") shouldBe 2
            CartRules.quantityOf(cart, "P0009") shouldBe null
        }

        test("무료 배송 안내는 배송비가 있을 때만 있고 진행은 0 에서 100 사이다") {
            val short = OrderAmounts.of(listOf(20_000L))
            SalesText.freeShippingHint(short) shouldBe SalesText.untilFreeShipping(20_000)
            SalesText.freeShippingHint(OrderAmounts.of(listOf(CommerceRules.FREE_SHIPPING_THRESHOLD))) shouldBe null
            OrderAmounts.freeShippingPercent(0) shouldBe 0
            OrderAmounts.freeShippingPercent(20_000) shouldBe 40
            OrderAmounts.freeShippingPercent(CommerceRules.FREE_SHIPPING_THRESHOLD - 1) shouldBe 99
            OrderAmounts.freeShippingPercent(CommerceRules.FREE_SHIPPING_THRESHOLD) shouldBe 100
            OrderAmounts.freeShippingPercent(CommerceRules.ORDER_AMOUNT_LIMIT) shouldBe 100
            OrderAmounts.freeShippingPercent(-1) shouldBe 0
        }

        test("주문 내역의 빈 목록과 끝 문구는 상태와 건수를 적는다") {
            OrderText.emptyFiltered(OrderStatus.PAID) shouldBe "결제 완료 상태의 주문이 없습니다"
            OrderText.allSeen(3) shouldBe "주문 3건을 모두 봤습니다"
        }
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
    }
}
