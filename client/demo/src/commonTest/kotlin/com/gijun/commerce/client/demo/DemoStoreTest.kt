package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import com.gijun.commerce.client.core.store.StorageKeys
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_STOCK
import com.gijun.commerce.client.demo.DemoFixture.Companion.GOOD_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.PUBLISHED_COUNT
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

class DemoStoreTest :
    FunSpec({
        test("처음 시작하면 시드를 저장한다") {
            val demo = DemoFixture()
            demo.storage.get(StorageKeys.DEMO_STATE).shouldNotBeNull()
            demo.api.allProducts().size shouldBe PUBLISHED_COUNT
        }

        test("상태는 다시 시작해도 남고 시계에 따라 계속 정리된다") {
            val first = DemoFixture()
            first.api.setCartLine(APPLE, 2)
            val placed = first.api.placeOrder("order-1", DemoFixture.ADDRESS)
            first.asAdmin { first.api.createCategory("도서") }

            val second = DemoFixture(first.storage, first.now + DemoFixture.DELAY)
            second.api.order(placed.orderId).status shouldBe OrderStatus.AWAITING_PAYMENT
            second.available(APPLE) shouldBe APPLE_STOCK - 2
            second.api.categories().any { it.name == "도서" } shouldBe true
            second.api.pay("pay-1", placed.orderId, GOOD_CARD)

            val third = DemoFixture(second.storage, second.now)
            third.api.order(placed.orderId).status shouldBe OrderStatus.PAID
            third.asAdmin { third.api.createCategory("음반") }.categoryId shouldBe "C0024"
        }

        test("깨졌거나 옛 저장본이면 시드에서 시작한다") {
            val broken = DemoFixture(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_STATE to "{not json")))
            broken.api.allProducts().size shouldBe PUBLISHED_COUNT

            val old = DemoFixture(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_STATE to "{\"version\":0}")))
            old.api.allProducts().size shouldBe PUBLISHED_COUNT
            old.storage.get(StorageKeys.DEMO_STATE).orEmpty().contains("\"categorySeq\":22") shouldBe true
        }

        test("저장한 저장본에는 지금 버전이 적힌다") {
            val saved = Json.parseToJsonElement(DemoFixture().storage.get(StorageKeys.DEMO_STATE).orEmpty()).jsonObject
            saved["version"] shouldBe JsonPrimitive(DemoState.VERSION)
        }

        test("버전 칸이 없는 저장본이면 시드에서 시작한다") {
            val first = DemoFixture()
            first.asAdmin { first.api.createCategory("도서") }
            val saved = Json.parseToJsonElement(first.storage.get(StorageKeys.DEMO_STATE).orEmpty()).jsonObject
            val unversioned = JsonObject(saved - "version").toString()

            val second = DemoFixture(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_STATE to unversioned)))
            second.api.categories().any { it.name == "도서" } shouldBe false
            second.storage.get(StorageKeys.DEMO_STATE).orEmpty().contains("\"categorySeq\":22") shouldBe true
        }

        test("버전이 다른 저장본이면 시드에서 시작한다") {
            val first = DemoFixture()
            first.asAdmin { first.api.createCategory("도서") }
            val saved = Json.parseToJsonElement(first.storage.get(StorageKeys.DEMO_STATE).orEmpty()).jsonObject

            listOf(JsonPrimitive(DemoState.VERSION - 1), JsonPrimitive(DemoState.VERSION + 1), JsonPrimitive("옛것")).forEach { version ->
                val other = JsonObject(saved + ("version" to version)).toString()
                val second = DemoFixture(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_STATE to other)))
                second.api.categories().any { it.name == "도서" } shouldBe false
            }
        }

        test("초기화하면 시드로 돌아간다") {
            val demo = DemoFixture()
            demo.confirmedOrder(APPLE, 2)
            demo.api.reset()
            demo.api.orders().items.isEmpty() shouldBe true
            demo.api.cart().lines.isEmpty() shouldBe true
            demo.available(APPLE) shouldBe APPLE_STOCK
        }

        test("재고 예약은 모든 줄을 판정하고 모자란 줄을 알린다") {
            val lines =
                listOf(
                    OrderLineRecord(1, "P0001", "사과", 1_000, 2, 2_000),
                    OrderLineRecord(2, "P0002", "배", 1_000, 5, 5_000),
                )
            val enough = listOf(StockRecord("P0001", 2, 0), StockRecord("P0002", 5, 0))
            Reservation.judge(lines, enough) shouldBe null

            val short = Reservation.judge(lines, listOf(StockRecord("P0001", 2, 0), StockRecord("P0002", 4, 9)))
            short?.reason shouldBe ReservationRejectReason.OUT_OF_STOCK
            short?.shortages shouldBe listOf(ShortageRecord("P0002", 5, 4))

            val unknown = Reservation.judge(lines, listOf(StockRecord("P0001", 0, 0)))
            unknown?.reason shouldBe ReservationRejectReason.UNKNOWN_PRODUCT
            unknown?.shortages shouldBe listOf(ShortageRecord("P0002", 5, 0))
        }
    })
