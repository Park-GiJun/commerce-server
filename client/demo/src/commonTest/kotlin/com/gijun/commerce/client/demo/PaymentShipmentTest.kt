package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.PaymentDeclineReason
import com.gijun.commerce.client.contract.PaymentStatus
import com.gijun.commerce.client.contract.ShipmentStatus
import com.gijun.commerce.client.core.model.AdminShipmentQuery
import com.gijun.commerce.client.core.model.Order
import com.gijun.commerce.client.core.store.StorageKeys
import com.gijun.commerce.client.demo.DemoFixture.Companion.ADDRESS
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_STOCK
import com.gijun.commerce.client.demo.DemoFixture.Companion.EXPIRED_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.GOOD_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.MINUTE
import com.gijun.commerce.client.demo.DemoFixture.Companion.NO_FUNDS_CARD
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class PaymentShipmentTest : FunSpec() {
    private val demo = DemoFixture()
    private val api = demo.api

    init {
        isolationMode = IsolationMode.InstancePerRoot

        test("모의 PG 는 끝 네 자리로 거절을 정한다") {
            MockPg.judge("0000") shouldBe PaymentDeclineReason.INSUFFICIENT_FUNDS
            MockPg.judge("9999") shouldBe PaymentDeclineReason.CARD_EXPIRED
            MockPg.judge("1111") shouldBe null
            MockPg.judge("0001") shouldBe null
        }

        test("승인되면 주문이 결제되고 재고가 확정되고 배송이 생긴다") {
            val orderId = demo.confirmedOrder(APPLE, 2)
            val total = api.order(orderId).totalAmount

            val payment = api.pay("pay-1", orderId, GOOD_CARD)
            payment.status shouldBe PaymentStatus.APPROVED
            payment.amount shouldBe total
            payment.cardLast4 shouldBe "1111"
            payment.declineReason shouldBe null

            api.order(orderId).status shouldBe OrderStatus.PAID
            demo.available(APPLE) shouldBe APPLE_STOCK - 2
            demo.reserved(APPLE) shouldBe 0
            val shipment = api.shipments(orderId).single()
            shipment.status shouldBe ShipmentStatus.READY
            shipment.shippingAddress shouldBe ADDRESS
            shipment.trackingNo shouldBe null
        }

        test("거절은 오류가 아니고 회원은 다시 결제할 수 있다") {
            val orderId = demo.confirmedOrder(APPLE, 2)

            val noFunds = api.pay("pay-1", orderId, NO_FUNDS_CARD)
            noFunds.status shouldBe PaymentStatus.DECLINED
            noFunds.declineReason shouldBe PaymentDeclineReason.INSUFFICIENT_FUNDS
            val expired = api.pay("pay-2", orderId, EXPIRED_CARD)
            expired.declineReason shouldBe PaymentDeclineReason.CARD_EXPIRED

            api.order(orderId).status shouldBe OrderStatus.AWAITING_PAYMENT
            demo.reserved(APPLE) shouldBe 2
            api.shipments(orderId).isEmpty() shouldBe true

            api.pay("pay-3", orderId, GOOD_CARD).status shouldBe PaymentStatus.APPROVED
            api.payments(orderId).map { it.status } shouldBe listOf(PaymentStatus.DECLINED, PaymentStatus.DECLINED, PaymentStatus.APPROVED)
        }

        test("한 주문의 승인은 많아야 한 번이다") {
            val orderId = demo.confirmedOrder()
            api.pay("pay-1", orderId, GOOD_CARD)
            assertApiError(ApiErrorCode.PAYMENT_NOT_ALLOWED) { api.pay("pay-2", orderId, GOOD_CARD) }
            api.payments(orderId).count { it.status == PaymentStatus.APPROVED } shouldBe 1
            api.shipments(orderId).size shouldBe 1
        }

        test("시한이 지나면 만료 전이어도 결제를 받지 않는다") {
            val orderId = demo.confirmedOrder()
            demo.advance(30 * MINUTE)
            api.pay("pay-1", orderId, NO_FUNDS_CARD).status shouldBe PaymentStatus.DECLINED
            demo.advance(1)
            api.order(orderId).status shouldBe OrderStatus.AWAITING_PAYMENT
            assertApiError(ApiErrorCode.PAYMENT_NOT_ALLOWED) { api.pay("pay-2", orderId, GOOD_CARD) }
            demo.advance(5 * MINUTE)
            api.order(orderId).status shouldBe OrderStatus.CANCELLED
            assertApiError(ApiErrorCode.PAYMENT_NOT_ALLOWED) { api.pay("pay-3", orderId, GOOD_CARD) }
        }

        test("결제는 재고가 잡힌 주문과 16자리 카드 번호가 있어야 한다") {
            api.setCartLine(APPLE, 1)
            val pending = api.placeOrder("order-1", ADDRESS)
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.pay("pay-1", pending.orderId, GOOD_CARD) }
            assertApiError(ApiErrorCode.ORDER_NOT_FOUND) { api.pay("pay-1", "no-such-order", GOOD_CARD) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.pay("pay-1", pending.orderId, "4111") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.pay("pay-1", pending.orderId, "4111-1111-1111-1111") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.pay(" ", pending.orderId, GOOD_CARD) }
        }

        test("같은 멱등 키는 첫 결과를 주고 요청이 다르면 거절한다") {
            val orderId = demo.confirmedOrder()
            val declined = api.pay("pay-1", orderId, NO_FUNDS_CARD)
            api.pay("pay-1", orderId, "5555555555550000") shouldBe declined
            assertApiError(ApiErrorCode.IDEMPOTENCY_KEY_REUSED) { api.pay("pay-1", orderId, GOOD_CARD) }
            assertApiError(ApiErrorCode.IDEMPOTENCY_KEY_REUSED) { api.pay("pay-1", "other-order", NO_FUNDS_CARD) }

            val approved = api.pay("pay-2", orderId, GOOD_CARD)
            api.pay("pay-2", orderId, GOOD_CARD) shouldBe approved
            api.payments(orderId).size shouldBe 2
        }

        test("카드 번호는 끝 네 자리만 남긴다") {
            val orderId = demo.confirmedOrder()
            api.pay("pay-1", orderId, NO_FUNDS_CARD)
            api.pay("pay-2", orderId, GOOD_CARD)
            val stored = demo.storage.get(StorageKeys.DEMO_STATE).orEmpty()
            stored.contains("\"cardLast4\":\"1111\"") shouldBe true
            stored.contains(GOOD_CARD) shouldBe false
            stored.contains(NO_FUNDS_CARD) shouldBe false
            stored.contains("41111111") shouldBe false
        }

        test("배송은 READY · SHIPPED · DELIVERED 로 가고 주문이 따라간다") {
            val orderId = demo.confirmedOrder()
            api.pay("pay-1", orderId, GOOD_CARD)
            val shipmentId = api.shipments(orderId).single().shipmentId
            demo.user = DemoFixture.ADMIN

            assertApiError(ApiErrorCode.INVALID_SHIPMENT_STATE) { api.deliverShipment(shipmentId) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.shipShipment(shipmentId, "  ") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.shipShipment(shipmentId, "ab-1234") }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.shipShipment(shipmentId, "1".repeat(31)) }

            demo.advance(MINUTE)
            val shipped = api.shipShipment(shipmentId, " 1234-5678 ")
            shipped.status shouldBe ShipmentStatus.SHIPPED
            shipped.trackingNo shouldBe "1234-5678"
            shipped.shippedAtMillis shouldBe demo.now
            buyerOrder(orderId).status shouldBe OrderStatus.SHIPPED
            assertApiError(ApiErrorCode.INVALID_SHIPMENT_STATE) { api.shipShipment(shipmentId, "9999") }

            demo.advance(MINUTE)
            val delivered = api.deliverShipment(shipmentId)
            delivered.status shouldBe ShipmentStatus.DELIVERED
            delivered.deliveredAtMillis shouldBe demo.now
            buyerOrder(orderId).status shouldBe OrderStatus.DELIVERED
            assertApiError(ApiErrorCode.INVALID_SHIPMENT_STATE) { api.deliverShipment(shipmentId) }
            assertApiError(ApiErrorCode.SHIPMENT_NOT_FOUND) { api.shipShipment("no-such-shipment", "1") }
            assertApiError(ApiErrorCode.SHIPMENT_NOT_FOUND) { api.deliverShipment("no-such-shipment") }
        }

        test("관리자 배송 목록은 모든 회원의 배송을 최신순으로 보여 준다") {
            val mine = demo.confirmedOrder(APPLE, 1, "order-1")
            api.pay("pay-1", mine, GOOD_CARD)
            demo.advance(MINUTE)
            demo.user = DemoFixture.OTHER
            val theirs = demo.confirmedOrder(APPLE, 1, "order-1")
            api.pay("pay-1", theirs, GOOD_CARD)

            demo.user = DemoFixture.ADMIN
            val all = api.adminShipments()
            all.items.map { it.orderId } shouldBe listOf(theirs, mine)
            all.nextCursor shouldBe null
            val first = api.adminShipments(AdminShipmentQuery(size = 1))
            first.items.map { it.orderId } shouldBe listOf(theirs)
            api.adminShipments(AdminShipmentQuery(cursor = first.nextCursor, size = 1)).items.map { it.orderId } shouldBe listOf(mine)

            api.shipShipment(all.items.first().shipmentId, "1234")
            api.adminShipments(AdminShipmentQuery(ShipmentStatus.READY)).items.map { it.orderId } shouldBe listOf(mine)
            api.adminShipments(AdminShipmentQuery(ShipmentStatus.SHIPPED)).items.map { it.orderId } shouldBe listOf(theirs)
            api.adminShipments(AdminShipmentQuery(ShipmentStatus.DELIVERED)).items.isEmpty() shouldBe true

            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminShipments(AdminShipmentQuery(size = 0)) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.adminShipments(AdminShipmentQuery(cursor = "12~P0001")) }
        }

        test("재고 총량은 입고와 판매 확정으로만 바뀐다") {
            suspend fun total() = demo.available(APPLE) + demo.reserved(APPLE)

            val cancelled = demo.confirmedOrder(APPLE, 3, "order-1")
            total() shouldBe APPLE_STOCK
            api.cancelOrder(cancelled)
            total() shouldBe APPLE_STOCK

            val paid = demo.confirmedOrder(APPLE, 4, "order-2")
            total() shouldBe APPLE_STOCK
            api.pay("pay-1", paid, NO_FUNDS_CARD)
            total() shouldBe APPLE_STOCK
            api.pay("pay-2", paid, GOOD_CARD)
            total() shouldBe APPLE_STOCK - 4

            demo.asAdmin { api.receiveStock("r-1", APPLE, 10) }
            total() shouldBe APPLE_STOCK + 6
        }
    }

    private suspend fun buyerOrder(orderId: String): Order {
        val before = demo.user
        demo.user = DemoFixture.BUYER
        return api.order(orderId).also { demo.user = before }
    }
}
