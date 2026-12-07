package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.OrderStatus
import com.gijun.commerce.client.contract.ReservationRejectReason
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import com.gijun.commerce.client.core.store.StorageKeys
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE_STOCK
import com.gijun.commerce.client.demo.DemoFixture.Companion.GOOD_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.PUBLISHED_COUNT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DemoStoreTest {
    @Test
    fun seedIsSavedOnFirstStart() =
        runTest {
            val demo = DemoFixture()
            assertNotNull(demo.storage.get(StorageKeys.DEMO_STATE))
            assertEquals(PUBLISHED_COUNT, demo.api.allProducts().size)
        }

    @Test
    fun stateSurvivesRestartAndKeepsSettlingByClock() =
        runTest {
            val first = DemoFixture()
            first.api.setCartLine(APPLE, 2)
            val placed = first.api.placeOrder("order-1", DemoFixture.ADDRESS)
            first.asAdmin { first.api.createCategory("도서") }

            val second = DemoFixture(first.storage, first.now + DemoFixture.DELAY)
            assertEquals(OrderStatus.AWAITING_PAYMENT, second.api.order(placed.orderId).status)
            assertEquals(APPLE_STOCK - 2, second.available(APPLE))
            assertTrue(second.api.categories().any { it.name == "도서" })
            second.api.pay("pay-1", placed.orderId, GOOD_CARD)

            val third = DemoFixture(second.storage, second.now)
            assertEquals(OrderStatus.PAID, third.api.order(placed.orderId).status)
            assertEquals("C0024", third.asAdmin { third.api.createCategory("음반") }.categoryId)
        }

    @Test
    fun brokenOrOldSaveStartsFromSeed() =
        runTest {
            val broken = DemoFixture(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_STATE to "{not json")))
            assertEquals(PUBLISHED_COUNT, broken.api.allProducts().size)

            val old = DemoFixture(InMemoryKeyValueStore(mapOf(StorageKeys.DEMO_STATE to "{\"version\":0}")))
            assertEquals(PUBLISHED_COUNT, old.api.allProducts().size)
            assertTrue(old.storage.get(StorageKeys.DEMO_STATE).orEmpty().contains("\"categorySeq\":22"))
        }

    @Test
    fun resetGoesBackToSeed() =
        runTest {
            val demo = DemoFixture()
            demo.confirmedOrder(APPLE, 2)
            demo.api.reset()
            assertTrue(demo.api.orders().items.isEmpty())
            assertTrue(demo.api.cart().lines.isEmpty())
            assertEquals(APPLE_STOCK, demo.available(APPLE))
        }

    @Test
    fun reservationJudgesAllLinesAndNamesTheShortOnes() {
        val lines =
            listOf(
                OrderLineRecord(1, "P0001", "사과", 1_000, 2, 2_000),
                OrderLineRecord(2, "P0002", "배", 1_000, 5, 5_000),
            )
        val enough = listOf(StockRecord("P0001", 2, 0), StockRecord("P0002", 5, 0))
        assertNull(Reservation.judge(lines, enough))

        val short = Reservation.judge(lines, listOf(StockRecord("P0001", 2, 0), StockRecord("P0002", 4, 9)))
        assertEquals(ReservationRejectReason.OUT_OF_STOCK, short?.reason)
        assertEquals(listOf(ShortageRecord("P0002", 5, 4)), short?.shortages)

        val unknown = Reservation.judge(lines, listOf(StockRecord("P0001", 0, 0)))
        assertEquals(ReservationRejectReason.UNKNOWN_PRODUCT, unknown?.reason)
        assertEquals(listOf(ShortageRecord("P0002", 5, 0)), unknown?.shortages)
    }
}
