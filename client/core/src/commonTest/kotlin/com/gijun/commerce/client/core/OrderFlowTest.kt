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
import com.gijun.commerce.client.core.model.OrderPage
import com.gijun.commerce.client.core.model.Payment
import com.gijun.commerce.client.core.model.ShippingAddress
import com.gijun.commerce.client.core.model.Shortage
import com.gijun.commerce.client.core.nav.MenuItem
import com.gijun.commerce.client.core.nav.OrderListParams
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.AddressField
import com.gijun.commerce.client.core.rule.AddressProblem
import com.gijun.commerce.client.core.rule.AddressRules
import com.gijun.commerce.client.core.rule.OrderPages
import com.gijun.commerce.client.core.rule.OrderProgress
import com.gijun.commerce.client.core.rule.OrderRules
import com.gijun.commerce.client.core.rule.PaymentWindow
import com.gijun.commerce.client.core.rule.StepState
import com.gijun.commerce.client.core.text.CheckoutText
import com.gijun.commerce.client.core.text.OrderText
import com.gijun.commerce.client.core.text.PaymentText
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class OrderFlowTest : FunSpec() {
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

    init {
        test("주문 · 주문서 주소를 읽고 로그인이 필요하다") {
            Route.parse("/checkout") shouldBe Route.Checkout
            Route.parse(Route.orderUrl(ORDER_ID)) shouldBe Route.Order(ORDER_ID)
            Route.parse("/orders/1") shouldBe Route.NotFound("/orders/1")
            Route.Checkout.requiresLogin shouldBe true
            Route.Order(ORDER_ID).requiresLogin shouldBe true
            MenuItem.ORDERS.isActive(Route.Order(ORDER_ID)) shouldBe true
            MenuItem.CART.isActive(Route.Checkout) shouldBe true
        }

        test("다시 읽은 주문만 목록의 제자리에서 바뀐다") {
            val other = order(OrderStatus.PAID).copy(orderId = "other")
            val page = OrderPage(listOf(order(OrderStatus.PENDING), other), "next")
            val fresh = order(OrderStatus.AWAITING_PAYMENT, NOW)

            OrderPages.refreshed(page, listOf(fresh)) shouldBe OrderPage(listOf(fresh, other), "next")
            OrderPages.refreshed(page, listOf(fresh.copy(orderId = "gone"))) shouldBe page
        }

        test("주문 내역 주소에 상태 필터가 담긴다") {
            OrderListParams().toUrl() shouldBe "/orders"
            OrderListParams(OrderStatus.AWAITING_PAYMENT).toUrl() shouldBe "/orders?status=AWAITING_PAYMENT"
            OrderListParams.parse("?status=PAID") shouldBe OrderListParams(OrderStatus.PAID)
            OrderListParams.parse("?status=nothing") shouldBe OrderListParams()
            OrderListParams.parse("") shouldBe OrderListParams()
            OrderListParams.FILTERS.toSet() shouldBe OrderStatus.entries.toSet()
        }

        test("결제는 결제 대기이고 시한 전일 때만 할 수 있다") {
            val waiting = order(OrderStatus.AWAITING_PAYMENT, deadline = NOW)
            OrderRules.canPay(waiting, NOW) shouldBe true
            OrderRules.isOverdue(waiting, NOW) shouldBe false
            OrderRules.canPay(waiting, NOW + 1) shouldBe false
            OrderRules.isOverdue(waiting, NOW + 1) shouldBe true
            OrderRules.canPay(order(OrderStatus.PAID, deadline = NOW), NOW) shouldBe false
            OrderRules.canPay(order(OrderStatus.PENDING), NOW) shouldBe false
            OrderRules.isOverdue(order(OrderStatus.CANCELLED, deadline = NOW), NOW + 1) shouldBe false
        }

        test("취소는 결제 전에만, 배송은 결제 뒤에만 있다") {
            OrderStatus.entries.filter { OrderRules.canCancel(it) } shouldBe listOf(OrderStatus.AWAITING_PAYMENT)
            OrderStatus.entries.filter { OrderRules.isSettling(it) } shouldBe listOf(OrderStatus.PENDING)
            OrderStatus.entries.filter { OrderRules.hasShipment(it) } shouldBe listOf(OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DELIVERED)
        }

        test("진행 단계는 상태 그림을 따른다") {
            OrderProgress.steps(OrderStatus.AWAITING_PAYMENT).map { it.state } shouldBe listOf(StepState.DONE, StepState.CURRENT, StepState.TODO, StepState.TODO, StepState.TODO)
            OrderProgress.steps(OrderStatus.PENDING).first().state shouldBe StepState.CURRENT
            OrderProgress.steps(OrderStatus.DELIVERED).all { it.state == StepState.DONE } shouldBe true
            OrderProgress.steps(OrderStatus.REJECTED).map { it.at to it.state } shouldBe listOf(OrderStatus.PENDING to StepState.DONE, OrderStatus.REJECTED to StepState.STOPPED)
            OrderProgress.steps(OrderStatus.CANCELLED).map { it.at } shouldBe listOf(OrderStatus.PENDING, OrderStatus.AWAITING_PAYMENT, OrderStatus.CANCELLED)
            OrderProgress.along(ShipmentStatus.entries, ShipmentStatus.SHIPPED).map { it.state } shouldBe listOf(StepState.DONE, StepState.CURRENT, StepState.TODO)
        }

        test("남은 시간은 초 단위로 올림하고 0 에서 멈춘다") {
            Format.countdown(PaymentWindow.WINDOW_MILLIS) shouldBe "30:00"
            Format.countdown(PaymentWindow.WINDOW_MILLIS - 1) shouldBe "30:00"
            Format.countdown(PaymentWindow.WINDOW_MILLIS - 1_000) shouldBe "29:59"
            Format.countdown(1) shouldBe "00:01"
            Format.countdown(0) shouldBe "00:00"
            Format.countdown(-5_000) shouldBe "00:00"
        }

        test("상태와 사유마다 문구가 따로 있다") {
            OrderStatus.entries.map { OrderText.status(it) }.toSet().size shouldBe OrderStatus.entries.size
            OrderText.step(OrderStatus.PENDING) shouldBe "주문 접수"
            val rejected = OrderText.note(order(OrderStatus.REJECTED, rejectReason = ReservationRejectReason.OUT_OF_STOCK), NOW)
            rejected.detail.endsWith(OrderText.CART_KEPT) shouldBe true
            OrderText.note(order(OrderStatus.REJECTED, rejectReason = ReservationRejectReason.UNKNOWN_PRODUCT), NOW).headline shouldNotBe rejected.headline
            OrderText.note(order(OrderStatus.CANCELLED, cancelReason = CancelReason.PAYMENT_EXPIRED), NOW).headline shouldNotBe OrderText.note(order(OrderStatus.CANCELLED, cancelReason = CancelReason.USER_REQUESTED), NOW).headline
            val waiting = order(OrderStatus.AWAITING_PAYMENT, deadline = NOW)
            OrderText.note(waiting, NOW + 1).headline shouldNotBe OrderText.note(waiting, NOW).headline
            PaymentText.declined(PaymentDeclineReason.CARD_EXPIRED) shouldNotBe PaymentText.declined(PaymentDeclineReason.INSUFFICIENT_FUNDS)
            PaymentText.card("1234") shouldBe "•••• 1234"
        }

        test("주문 줄 요약은 첫 줄의 이름을 적고 나머지는 센다") {
            OrderText.linesSummary(order(OrderStatus.PAID)) shouldBe "부사 사과 3kg"
            OrderText.linesSummary(order(OrderStatus.PAID, lineNames = listOf("부사 사과 3kg", "신고 배 5kg", "한라봉 3kg"))) shouldBe "부사 사과 3kg 외 2건"
        }

        test("배송지는 공백을 지운 뒤 세 칸이 모두 있어야 한다") {
            AddressRules.problems(address).isEmpty() shouldBe true
            AddressRules.problems(ShippingAddress("  ", "010", "")) shouldBe mapOf(
                AddressField.RECIPIENT_NAME to AddressProblem.MISSING,
                AddressField.RECIPIENT_PHONE to AddressProblem.INVALID,
                AddressField.ADDRESS to AddressProblem.MISSING,
            )
            AddressRules.trimmed(ShippingAddress(" 홍길동 ", " 010-0000-0000", "서울시 어딘가 1 ")) shouldBe address
        }

        test("배송지는 길이와 전화번호 형식을 따른다") {
            fun problems(
                name: String = address.recipientName,
                phone: String = address.recipientPhone,
                where: String = address.address,
            ) = AddressRules.problems(ShippingAddress(name, phone, where))

            problems(name = "가".repeat(50)).isEmpty() shouldBe true
            problems(name = "가".repeat(51)) shouldBe mapOf(AddressField.RECIPIENT_NAME to AddressProblem.INVALID)
            problems(name = " " + "가".repeat(50) + " ").isEmpty() shouldBe true
            problems(where = "가".repeat(200)).isEmpty() shouldBe true
            problems(where = "가".repeat(201)) shouldBe mapOf(AddressField.ADDRESS to AddressProblem.INVALID)
            listOf("021234567", "010-0000-0000", "0101234567890").forEach { withClue(it) { problems(phone = it).isEmpty() shouldBe true } }
            listOf("02123456", "010-0000-00000", "010 0000 0000", "+821000000000", "010-abcd-0000").forEach {
                withClue(it) { problems(phone = it) shouldBe mapOf(AddressField.RECIPIENT_PHONE to AddressProblem.INVALID) }
            }
            AddressField.entries.forEach { field ->
                CheckoutText.problem(field, AddressProblem.INVALID) shouldNotBe CheckoutText.problem(field, AddressProblem.MISSING)
            }
            CheckoutText.maxLength(AddressField.RECIPIENT_PHONE) shouldBe 13
        }

        test("늦은 승인은 취소된 주문에 승인된 결제가 붙은 것이다") {
            fun payment(status: PaymentStatus) = Payment("p", ORDER_ID, 1_000, status, "1234", NOW)
            val approved = listOf(payment(PaymentStatus.DECLINED), payment(PaymentStatus.APPROVED))
            OrderRules.isLateApproval(OrderStatus.CANCELLED, approved) shouldBe true
            OrderRules.isLateApproval(OrderStatus.CANCELLED, listOf(payment(PaymentStatus.DECLINED))) shouldBe false
            OrderRules.isLateApproval(OrderStatus.CANCELLED, emptyList()) shouldBe false
            OrderRules.isLateApproval(OrderStatus.PAID, approved) shouldBe false
            PaymentText.lateApproval.headline.contains("취소된 뒤") shouldBe true
            PaymentText.lateApproval.detail.contains("환불") shouldBe true
        }

        test("모자란 상품 문구는 요청 수량과 남은 수량을 알린다") {
            val short = OrderText.shortage(Shortage("P0013", 5, 3), ReservationRejectReason.OUT_OF_STOCK)
            withClue(short) { (short.contains("5개") && short.contains("3개")) shouldBe true }
            OrderText.shortage(Shortage("P0004", 1, 0), ReservationRejectReason.OUT_OF_STOCK).contains("재고가 없") shouldBe true
            OrderText.shortage(Shortage("P0099", 1, 0), ReservationRejectReason.UNKNOWN_PRODUCT).contains("재고") shouldBe false
        }
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
        const val ORDER_ID = "00000000-0000-4000-8000-000000000001"
    }
}
