package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.BucketGranularity
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.RecommendationBasis
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.platform.InMemoryKeyValueStore
import com.gijun.commerce.client.core.rule.SalesWindow
import com.gijun.commerce.client.demo.DemoFixture.Companion.ADDRESS
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.DELAY
import com.gijun.commerce.client.demo.DemoFixture.Companion.GOOD_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.MINUTE
import com.gijun.commerce.client.demo.DemoFixture.Companion.NO_FUNDS_CARD
import com.gijun.commerce.client.demo.DemoFixture.Companion.OTHER
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR
import com.gijun.commerce.client.demo.DemoFixture.Companion.START
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SalesRankingTest {
    private val demo = DemoFixture()
    private val api = demo.api
    private var orderSeq = 0

    private suspend fun buy(vararg lines: Pair<String, Long>) {
        val key = "sale-" + (++orderSeq)
        lines.forEach { (productId, quantity) -> api.setCartLine(productId, quantity) }
        val placed = api.placeOrder(key, ADDRESS)
        demo.advance(DELAY)
        api.pay("pay-$key", placed.orderId, GOOD_CARD)
    }

    private suspend fun realtime(): List<String> = api.realtimeRanking().map { it.product.productId }

    private suspend fun popular(): List<String> = api.popularRanking().map { it.product.productId }

    @Test
    fun onlyPaidOrdersAreCounted() =
        runTest {
            assertTrue(realtime().isEmpty() && popular().isEmpty())
            val waiting = demo.confirmedOrder(APPLE, 3, "waiting")
            api.order(waiting)
            assertTrue(popular().isEmpty())
            api.pay("declined", waiting, NO_FUNDS_CARD)
            assertTrue(popular().isEmpty())
            api.cancelOrder(waiting)
            assertTrue(popular().isEmpty())

            buy(PEAR to 2L)
            assertEquals(listOf(PEAR), realtime())
            val ranked = api.popularRanking().single()
            assertEquals(1, ranked.rank)
            assertEquals(api.product(PEAR).name, ranked.product.name)
            assertEquals(api.product(PEAR).categoryId, ranked.product.categoryId)
        }

    @Test
    fun ranksByQuantityThenMostRecentSaleThenProductId() =
        runTest {
            buy(MANDARIN to 1L)
            buy(APPLE to 2L, PEAR to 2L)
            demo.advance(2 * MINUTE)
            buy(COFFEE to 2L)
            demo.advance(2 * MINUTE)
            buy(MANDARIN to 4L)
            assertEquals(listOf(MANDARIN, COFFEE, APPLE, PEAR), realtime())
            assertEquals(listOf(MANDARIN, APPLE, PEAR, COFFEE), popular())
            assertEquals(listOf(1, 2, 3, 4), api.popularRanking().map { it.rank })
            assertEquals(listOf(MANDARIN, COFFEE), api.realtimeRanking(2).map { it.product.productId })
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.realtimeRanking(0) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.popularRanking(DisplayRules.RANKING_SIZE_MAX + 1) }
        }

    @Test
    fun realtimeSlidesOutAfterAnHourAndPopularAfterSevenDays() =
        runTest {
            buy(APPLE to 1L)
            demo.advance(59 * MINUTE - DELAY)
            assertEquals(listOf(APPLE), realtime())
            demo.advance(MINUTE)
            assertTrue(realtime().isEmpty())
            assertEquals(listOf(APPLE), popular())
            demo.advance(167 * HOUR - 60 * MINUTE)
            assertEquals(listOf(APPLE), popular())
            demo.advance(HOUR)
            assertTrue(popular().isEmpty())
        }

    @Test
    fun bucketsAreKeyedByPaidTimeAndSweptAfterRetention() =
        runTest {
            demo.advance(17 * MINUTE + 5_000)
            buy(APPLE to 2L)
            val paidAt = demo.now
            buy(APPLE to 3L)
            val buckets = storedState().salesBuckets
            assertEquals(
                setOf(
                    SalesBucketRecord(BucketGranularity.MINUTE, APPLE, SalesWindow.bucketStart(BucketGranularity.MINUTE, paidAt), 5),
                    SalesBucketRecord(BucketGranularity.HOUR, APPLE, START, 5),
                ),
                buckets.toSet(),
            )
            val purchase = storedState().purchases.single()
            assertEquals(5, purchase.quantity)
            assertEquals(paidAt, purchase.firstPaidAt)
            assertEquals(demo.now, purchase.lastPaidAt)

            demo.advance(2 * HOUR + MINUTE)
            popular()
            assertEquals(listOf(BucketGranularity.HOUR), storedState().salesBuckets.map { it.granularity })
            demo.advance(8 * 24 * HOUR)
            popular()
            assertTrue(storedState().salesBuckets.isEmpty())
            assertEquals(1, storedState().purchases.size)
        }

    @Test
    fun minuteAndHourBucketsCountTheSameSales() =
        runTest {
            buy(APPLE to 2L, PEAR to 1L)
            demo.advance(3 * MINUTE)
            buy(APPLE to 4L)
            val buckets = storedState().salesBuckets
            listOf(APPLE, PEAR).forEach { productId ->
                val minute = buckets.filter { it.granularity == BucketGranularity.MINUTE && it.productId == productId }.sumOf { it.quantity }
                val hour = buckets.filter { it.granularity == BucketGranularity.HOUR && it.productId == productId }.sumOf { it.quantity }
                assertEquals(minute, hour)
            }
            assertEquals(6, buckets.filter { it.granularity == BucketGranularity.HOUR && it.productId == APPLE }.sumOf { it.quantity })
        }

    @Test
    fun recommendationsNeedLoginAndFallBackToPopular() =
        runTest {
            demo.user = OTHER
            buy(COFFEE to 3L)
            buy(APPLE to 1L)
            demo.user = DemoFixture.BUYER
            val fallback = api.recommendations()
            assertEquals(RecommendationBasis.POPULAR, fallback.basis)
            assertEquals(listOf(COFFEE, APPLE), fallback.items.map { it.productId })
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.recommendations(0) }
            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.recommendations() }
        }

    @Test
    fun recommendationsPickUnboughtProductsOfBoughtCategories() =
        runTest {
            demo.user = OTHER
            buy(COFFEE to 5L)
            buy(PEAR to 2L)
            buy(APPLE to 3L)
            buy(RED_APPLE to 1L)
            demo.user = DemoFixture.BUYER
            buy(APPLE to 1L)
            val picked = api.recommendations()
            assertEquals(RecommendationBasis.PURCHASED_CATEGORY, picked.basis)
            assertEquals(listOf(PEAR, RED_APPLE, COFFEE), picked.items.map { it.productId })
            assertEquals(listOf(PEAR), api.recommendations(1).items.map { it.productId })

            demo.user = OTHER
            val others = api.recommendations()
            assertEquals(RecommendationBasis.PURCHASED_CATEGORY, others.basis)
            assertTrue(others.items.isEmpty())
        }

    private fun storedState(): DemoState = DemoStore(demo.storage).load() ?: error("저장본이 없다")

    @Test
    fun shopSeedShowsEveryAreaFromTheStart() =
        runTest {
            val shop = DemoCommerceApi(InMemoryKeyValueStore(), { START }) { DemoFixture.BUYER }
            val promotions = shop.promotions()
            assertEquals("키보드 주간 · 기계식 키보드는 한 대만 담아도 배송비가 없습니다", promotions.strip?.title)
            assertEquals(listOf("조립 PC 입문 기획전", "키보드 주간", "재택근무 책상 꾸리기"), promotions.banners.map { it.title })
            assertTrue(promotions.banners.all { it.imageUrl != null && it.linkUrl != null })
            val exhibitions = shop.exhibitions()
            assertEquals(promotions.banners.map { it.title }, exhibitions.map { it.title })
            assertTrue(exhibitions.all { it.products.size == DisplayRules.EXHIBITION_PREVIEW_PRODUCTS })
            assertEquals(8, shop.exhibition(exhibitions.first().exhibitionId).products.size)
            assertEquals(DisplayRules.RANKING_SIZE_DEFAULT, shop.popularRanking().size)
            assertEquals("기계식 키보드 87키 적축", shop.popularRanking().first().product.name)
            assertTrue(shop.realtimeRanking().size >= 5)
            assertEquals(RecommendationBasis.POPULAR, shop.recommendations().basis)
            val seeded = DemoSeed.state(START)
            assertEquals(DemoDisplaySeed.EXHIBITIONS.size, seeded.exhibitions.size)
            assertEquals(DemoDisplaySeed.STRIPS.size + 3, seeded.promotions.size)
            assertTrue(seeded.orders.isEmpty() && seeded.purchases.isEmpty())
        }

    private companion object {
        const val HOUR = 60 * MINUTE
        const val MANDARIN = "P0003"
        const val COFFEE = "P0005"
        const val RED_APPLE = "P0018"
    }
}
