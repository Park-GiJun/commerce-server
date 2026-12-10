package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.CancelReason
import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.OrderQuery
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.model.Shortage
import com.gijun.commerce.client.demo.DemoFixture.Companion.ADDRESS
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_PRICE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_STOCK
import com.gijun.commerce.client.demo.DemoFixture.Companion.DELAY
import com.gijun.commerce.client.demo.DemoFixture.Companion.GOOD_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.MINUTE
import com.gijun.commerce.client.demo.DemoFixture.Companion.OTHER
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR_PRICE
import com.gijun.commerce.client.demo.DemoFixture.Companion.SLIM_KEYBOARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.SLIM_KEYBOARD_STOCK
import com.gijun.commerce.client.demo.DemoFixture.Companion.SOLD_OUT
import com.gijun.commerce.client.demo.DemoFixture.Companion.START
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class OrderTest : FunSpec() {
    private val demo = DemoFixture()
    private val api = demo.api

    init {
        isolationMode = IsolationMode.InstancePerRoot

        test("주문은 재고가 잡힐 때까지 PENDING 이고 그 뒤 30분 동안 결제를 기다린다") {
            api.setCartLine(APPLE, 2)
            val placed = api.placeOrder("order-1", ADDRESS)
            placed.status shouldBe OrderStatus.PENDING
            api.order(placed.orderId).status shouldBe OrderStatus.PENDING
            api.order(placed.orderId).paymentDeadlineMillis shouldBe null
            demo.available(APPLE) shouldBe APPLE_STOCK
            api.cart().lines.size shouldBe 1

            demo.advance(DELAY - 1)
            api.order(placed.orderId).status shouldBe OrderStatus.PENDING
            demo.advance(1)
            val order = api.order(placed.orderId)
            order.status shouldBe OrderStatus.AWAITING_PAYMENT
            order.paymentDeadlineMillis shouldBe START + DELAY + 30 * MINUTE
            demo.available(APPLE) shouldBe APPLE_STOCK - 2
            demo.reserved(APPLE) shouldBe 2
            api.cart().lines.isEmpty() shouldBe true
        }

        test("금액은 단가 × 수량에 배송비를 더한 것이다") {
            api.setCartLine(APPLE, 2)
            val small = api.order(api.placeOrder("order-1", ADDRESS).orderId)
            small.lines.single().lineAmount shouldBe APPLE_PRICE * 2
            small.lines.single().unitPrice shouldBe APPLE_PRICE
            small.itemsAmount shouldBe 37_800
            small.shippingFee shouldBe 3_000
            small.totalAmount shouldBe 40_800
            small.shippingAddress shouldBe ADDRESS

            api.setCartLine(PEAR, 1)
            val large = api.order(api.placeOrder("order-2", ADDRESS).orderId)
            large.lines.map { it.lineNo } shouldBe listOf(1, 2)
            large.itemsAmount shouldBe APPLE_PRICE * 2 + PEAR_PRICE
            large.shippingFee shouldBe 0
            large.totalAmount shouldBe large.itemsAmount
        }

        test("한 줄이라도 모자라면 주문 전체가 거절된다") {
            api.setCartLine(APPLE, 2)
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK + 1)
            val placed = api.placeOrder("order-1", ADDRESS)
            demo.advance(DELAY)

            val order = api.order(placed.orderId)
            order.status shouldBe OrderStatus.REJECTED
            order.rejectReason shouldBe ReservationRejectReason.OUT_OF_STOCK
            order.paymentDeadlineMillis shouldBe null
            demo.available(APPLE) shouldBe APPLE_STOCK
            demo.reserved(APPLE) shouldBe 0
            demo.available(SLIM_KEYBOARD) shouldBe SLIM_KEYBOARD_STOCK
            api.cart().lines.size shouldBe 2
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.pay("pay-1", placed.orderId, GOOD_CARD) }
        }

        test("품절 상품은 담을 수 있지만 주문은 거절된다") {
            val orderId = demo.confirmedOrder(SOLD_OUT)
            api.order(orderId).status shouldBe OrderStatus.REJECTED
        }

        test("먼저 온 주문이 마지막 재고를 가져간다") {
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK)
            val first = api.placeOrder("order-1", ADDRESS)
            demo.advance(1)
            demo.user = OTHER
            api.setCartLine(SLIM_KEYBOARD, 1)
            val second = api.placeOrder("order-1", ADDRESS)
            demo.advance(DELAY)

            api.order(second.orderId).status shouldBe OrderStatus.REJECTED
            demo.user = DemoFixture.BUYER
            api.order(first.orderId).status shouldBe OrderStatus.AWAITING_PAYMENT
            demo.available(SLIM_KEYBOARD) shouldBe 0
        }

        test("접수 뒤에 바꾼 줄은 장바구니에 남는다") {
            api.setCartLine(APPLE, 1)
            api.setCartLine(PEAR, 1)
            val placed = api.placeOrder("order-1", ADDRESS)
            demo.advance(1)
            api.setCartLine(PEAR, 3)
            demo.advance(DELAY)

            api.order(placed.orderId).status shouldBe OrderStatus.AWAITING_PAYMENT
            api.cart().lines.map { it.productId } shouldBe listOf(PEAR)
            api.cart().lines.single().quantity shouldBe 3
            api.order(placed.orderId).lines.first { it.productId == PEAR }.quantity shouldBe 1
        }

        test("빈 장바구니와 빈 배송지는 받지 않는다") {
            assertApiError(ApiErrorCode.CART_EMPTY) { api.placeOrder("order-1", ADDRESS) }
            api.setCartLine(APPLE, 1)
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.placeOrder("order-1", ADDRESS.copy(address = " ")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.placeOrder(" ", ADDRESS) }
            api.orders().items.isEmpty() shouldBe true
        }

        test("같은 멱등 키는 같은 주문을 주고 배송지가 다르면 거절한다") {
            api.setCartLine(APPLE, 1)
            val first = api.placeOrder("order-1", ADDRESS)
            demo.advance(DELAY)
            val again = api.placeOrder("order-1", ADDRESS)
            again.orderId shouldBe first.orderId
            again.status shouldBe OrderStatus.AWAITING_PAYMENT
            api.orders().items.size shouldBe 1
            assertApiError(ApiErrorCode.IDEMPOTENCY_KEY_REUSED) { api.placeOrder("order-1", ADDRESS.copy(address = "다른 주소")) }

            assertApiError(ApiErrorCode.CART_EMPTY) { api.placeOrder("order-2", ADDRESS) }
            api.setCartLine(APPLE, 1)
            api.placeOrder("order-2", ADDRESS).status shouldBe OrderStatus.PENDING
            api.orders().items.size shouldBe 2
        }

        test("한도를 넘거나 넘침이 나는 금액은 처리할 수 없는 요청이다") {
            val pricey = demo.asAdmin { api.publishProduct(api.createProduct(APPLE_PEAR, "아주 비싼 상품", "", 2_000_000_000).productId) }
            api.setCartLine(pricey.productId, 99)
            assertStatusError(ApiException.UNPROCESSABLE) { api.placeOrder("order-1", ADDRESS) }
            api.removeCartLine(pricey.productId)

            val huge = demo.asAdmin { api.publishProduct(api.createProduct(APPLE_PEAR, "넘치는 상품", "", Long.MAX_VALUE).productId) }
            api.setCartLine(huge.productId, 2)
            assertStatusError(ApiException.UNPROCESSABLE) { api.placeOrder("order-1", ADDRESS) }
            api.orders().items.isEmpty() shouldBe true
        }

        test("회원은 결제 대기일 때만 취소하고 재고가 돌아온다") {
            api.setCartLine(APPLE, 2)
            val placed = api.placeOrder("order-1", ADDRESS)
            assertApiError(ApiErrorCode.INVALID_ORDER_STATE) { api.cancelOrder(placed.orderId) }
            demo.advance(DELAY)

            val cancelled = api.cancelOrder(placed.orderId)
            cancelled.status shouldBe OrderStatus.CANCELLED
            cancelled.cancelReason shouldBe CancelReason.USER_REQUESTED
            demo.available(APPLE) shouldBe APPLE_STOCK
            demo.reserved(APPLE) shouldBe 0
            assertApiError(ApiErrorCode.INVALID_ORDER_STATE) { api.cancelOrder(placed.orderId) }
            assertApiError(ApiErrorCode.PAYMENT_NOT_ALLOWED) { api.pay("pay-1", placed.orderId, GOOD_CARD) }
        }

        test("결제하지 않은 주문은 시한 5분 뒤 만료되고 재고가 돌아온다") {
            val orderId = demo.confirmedOrder(APPLE, 2)
            demo.advance(35 * MINUTE)
            api.order(orderId).status shouldBe OrderStatus.AWAITING_PAYMENT
            demo.reserved(APPLE) shouldBe 2

            demo.advance(1)
            val expired = api.order(orderId)
            expired.status shouldBe OrderStatus.CANCELLED
            expired.cancelReason shouldBe CancelReason.PAYMENT_EXPIRED
            demo.available(APPLE) shouldBe APPLE_STOCK
            demo.reserved(APPLE) shouldBe 0
        }

        test("만료된 예약의 재고는 뒤의 주문이 쓸 수 있다") {
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK)
            val first = api.placeOrder("order-1", ADDRESS)
            demo.advance(40 * MINUTE)
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK)
            val second = api.placeOrder("order-2", ADDRESS)
            demo.advance(DELAY)

            api.order(first.orderId).status shouldBe OrderStatus.CANCELLED
            api.order(second.orderId).status shouldBe OrderStatus.AWAITING_PAYMENT
            api.orders().items.map { it.orderId } shouldBe listOf(second.orderId, first.orderId)
            api.orders(OrderQuery(OrderStatus.CANCELLED)).items.map { it.orderId } shouldBe listOf(first.orderId)
        }

        test("주문 내역은 최신순이고 커서로 넘긴다") {
            val pageSize = CommerceRules.PAGE_SIZE_DEFAULT
            val placed =
                (1..pageSize + 2).map { index ->
                    api.setCartLine(APPLE, 1)
                    val orderId = api.placeOrder("order-$index", ADDRESS).orderId
                    demo.advance(DELAY)
                    orderId
                }
            api.cancelOrder(placed.first())

            val first = api.orders()
            first.items.map { it.orderId } shouldBe placed.reversed().take(pageSize)
            val second = api.orders(OrderQuery(cursor = first.nextCursor))
            second.items.map { it.orderId } shouldBe placed.reversed().drop(pageSize)
            second.nextCursor shouldBe null

            val waiting = api.orders(OrderQuery(OrderStatus.AWAITING_PAYMENT))
            waiting.items.size shouldBe pageSize
            val waitingRest = api.orders(OrderQuery(OrderStatus.AWAITING_PAYMENT, waiting.nextCursor))
            waitingRest.items.map { it.orderId } shouldBe listOf(placed[1])
            api.orders(OrderQuery(OrderStatus.CANCELLED)).items.map { it.orderId } shouldBe listOf(placed.first())
            api.orders(OrderQuery(OrderStatus.CANCELLED)).nextCursor shouldBe null
        }

        test("잘못된 주문 커서는 INVALID_REQUEST 다") {
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.orders(OrderQuery(cursor = "nowhere")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.orders(OrderQuery(cursor = "12~not-an-order")) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.orders(OrderQuery(size = 0)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.orders(OrderQuery(size = CommerceRules.PAGE_SIZE_MAX + 1)) }
        }

        test("주문 내역은 페이지 크기를 받는다") {
            val placed =
                (1..3).map { index ->
                    api.setCartLine(APPLE, 1)
                    api.placeOrder("order-$index", ADDRESS).orderId.also { demo.advance(DELAY) }
                }
            val first = api.orders(OrderQuery(size = 2))
            first.items.map { it.orderId } shouldBe placed.reversed().take(2)
            api.orders(OrderQuery(cursor = first.nextCursor, size = 2)).items.map { it.orderId } shouldBe listOf(placed.first())
        }

        test("거절된 주문은 모자란 상품을 남기고 상세에서만 보여 준다") {
            api.setCartLine(APPLE, 1)
            api.setCartLine(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK + 2)
            api.setCartLine(SOLD_OUT, 1)
            val orderId = api.placeOrder("order-1", ADDRESS).orderId
            demo.advance(DELAY)
            val order = api.order(orderId)
            order.status shouldBe OrderStatus.REJECTED
            order.shortages.sortedBy { it.productId } shouldBe listOf(Shortage(SOLD_OUT, 1, 0), Shortage(SLIM_KEYBOARD, SLIM_KEYBOARD_STOCK + 2, SLIM_KEYBOARD_STOCK))
            api.orders().items.single().shortages.isEmpty() shouldBe true

            demo.asAdmin { api.receiveStock("r-1", SOLD_OUT, 5) }
            api.order(orderId).shortages.first { it.productId == SOLD_OUT }.available shouldBe 0L
            api.removeCartLine(SLIM_KEYBOARD)
            api.removeCartLine(SOLD_OUT)
            api.order(demo.confirmedOrder(APPLE, 1, "order-2")).shortages.isEmpty() shouldBe true
        }

        test("배송지는 값 규칙을 따른다") {
            api.setCartLine(APPLE, 1)
            val longName = "가".repeat(CommerceRules.RECIPIENT_NAME_MAX_LENGTH + 1)
            val longAddress = "가".repeat(CommerceRules.ADDRESS_MAX_LENGTH + 1)
            listOf(
                ADDRESS.copy(recipientName = longName),
                ADDRESS.copy(address = longAddress),
                ADDRESS.copy(recipientPhone = "010 0000 0000"),
                ADDRESS.copy(recipientPhone = "010-0000"),
                ADDRESS.copy(recipientPhone = "010-0000-00000"),
                ADDRESS.copy(recipientPhone = "+82-10-0000-00"),
                ADDRESS.copy(recipientName = " "),
            ).forEach { address -> assertApiError(ApiErrorCode.INVALID_REQUEST) { api.placeOrder("order-1", address) } }
            api.orders().items.isEmpty() shouldBe true

            val edge =
                ShippingAddress(
                    "가".repeat(CommerceRules.RECIPIENT_NAME_MAX_LENGTH),
                    "021234567",
                    "가".repeat(CommerceRules.ADDRESS_MAX_LENGTH),
                )
            api.placeOrder("order-1", edge).status shouldBe OrderStatus.PENDING
        }

        test("주문은 회원 한 명의 것이다") {
            val orderId = demo.confirmedOrder()
            demo.user = OTHER
            api.orders().items.isEmpty() shouldBe true
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.order(orderId) }
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.cancelOrder(orderId) }
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.pay("pay-1", orderId, GOOD_CARD) }
            api.payments(orderId).isEmpty() shouldBe true
            api.shipments(orderId).isEmpty() shouldBe true

            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.orders() }
            assertStatusError(ApiException.UNAUTHORIZED) { api.placeOrder("order-9", ADDRESS) }
        }
    }
}
