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
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SalesRankingTest : FunSpec() {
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

    init {
        isolationMode = IsolationMode.InstancePerRoot

        test("결제된 주문만 센다") {
            (realtime().isEmpty() && popular().isEmpty()) shouldBe true
            val waiting = demo.confirmedOrder(APPLE, 3, "waiting")
            api.order(waiting)
            popular().isEmpty() shouldBe true
            api.pay("declined", waiting, NO_FUNDS_CARD)
            popular().isEmpty() shouldBe true
            api.cancelOrder(waiting)
            popular().isEmpty() shouldBe true

            buy(PEAR to 2L)
            realtime() shouldBe listOf(PEAR)
            val ranked = api.popularRanking().single()
            ranked.rank shouldBe 1
            ranked.product.name shouldBe api.product(PEAR).name
            ranked.product.categoryId shouldBe api.product(PEAR).categoryId
        }

        test("순위는 수량, 최근 판매, 상품 번호 순이다") {
            buy(MANDARIN to 1L)
            buy(APPLE to 2L, PEAR to 2L)
            demo.advance(2 * MINUTE)
            buy(COFFEE to 2L)
            demo.advance(2 * MINUTE)
            buy(MANDARIN to 4L)
            realtime() shouldBe listOf(MANDARIN, COFFEE, APPLE, PEAR)
            popular() shouldBe listOf(MANDARIN, APPLE, PEAR, COFFEE)
            api.popularRanking().map { it.rank } shouldBe listOf(1, 2, 3, 4)
            api.realtimeRanking(2).map { it.product.productId } shouldBe listOf(MANDARIN, COFFEE)
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.realtimeRanking(0) }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.popularRanking(DisplayRules.RANKING_SIZE_MAX + 1) }
        }

        test("실시간 순위는 한 시간, 인기 순위는 7일이 지나면 빠진다") {
            buy(APPLE to 1L)
            demo.advance(59 * MINUTE - DELAY)
            realtime() shouldBe listOf(APPLE)
            demo.advance(MINUTE)
            realtime().isEmpty() shouldBe true
            popular() shouldBe listOf(APPLE)
            demo.advance(167 * HOUR - 60 * MINUTE)
            popular() shouldBe listOf(APPLE)
            demo.advance(HOUR)
            popular().isEmpty() shouldBe true
        }

        test("버킷은 결제 시각으로 묶고 보존 기간이 지나면 지운다") {
            demo.advance(17 * MINUTE + 5_000)
            buy(APPLE to 2L)
            val paidAt = demo.now
            buy(APPLE to 3L)
            val buckets = storedState().salesBuckets
            buckets.toSet() shouldBe setOf(
                SalesBucketRecord(BucketGranularity.MINUTE, APPLE, SalesWindow.bucketStart(BucketGranularity.MINUTE, paidAt), 5),
                SalesBucketRecord(BucketGranularity.HOUR, APPLE, START, 5),
            )
            val purchase = storedState().purchases.single()
            purchase.quantity shouldBe 5
            purchase.firstPaidAt shouldBe paidAt
            purchase.lastPaidAt shouldBe demo.now

            demo.advance(2 * HOUR + MINUTE)
            popular()
            storedState().salesBuckets.map { it.granularity } shouldBe listOf(BucketGranularity.HOUR)
            demo.advance(8 * 24 * HOUR)
            popular()
            storedState().salesBuckets.isEmpty() shouldBe true
            storedState().purchases.size shouldBe 1
        }

        test("분 버킷과 시간 버킷은 같은 판매를 센다") {
            buy(APPLE to 2L, PEAR to 1L)
            demo.advance(3 * MINUTE)
            buy(APPLE to 4L)
            val buckets = storedState().salesBuckets
            listOf(APPLE, PEAR).forEach { productId ->
                val minute = buckets.filter { it.granularity == BucketGranularity.MINUTE && it.productId == productId }.sumOf { it.quantity }
                val hour = buckets.filter { it.granularity == BucketGranularity.HOUR && it.productId == productId }.sumOf { it.quantity }
                hour shouldBe minute
            }
            buckets.filter { it.granularity == BucketGranularity.HOUR && it.productId == APPLE }.sumOf { it.quantity } shouldBe 6
        }

        test("맞춤상품은 로그인이 필요하고 산 것이 없으면 인기 상품을 준다") {
            demo.user = OTHER
            buy(COFFEE to 3L)
            buy(APPLE to 1L)
            demo.user = DemoFixture.BUYER
            val fallback = api.recommendations()
            fallback.basis shouldBe RecommendationBasis.POPULAR
            fallback.items.map { it.productId } shouldBe listOf(COFFEE, APPLE)
            assertApiError(ApiErrorCode.INVALID_REQUEST) { api.recommendations(0) }
            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.recommendations() }
        }

        test("맞춤상품은 산 분류에서 사지 않은 상품을 고른다") {
            demo.user = OTHER
            buy(COFFEE to 5L)
            buy(PEAR to 2L)
            buy(APPLE to 3L)
            buy(RED_APPLE to 1L)
            demo.user = DemoFixture.BUYER
            buy(APPLE to 1L)
            val picked = api.recommendations()
            picked.basis shouldBe RecommendationBasis.PURCHASED_CATEGORY
            picked.items.map { it.productId } shouldBe listOf(PEAR, RED_APPLE, COFFEE)
            api.recommendations(1).items.map { it.productId } shouldBe listOf(PEAR)

            demo.user = OTHER
            val others = api.recommendations()
            others.basis shouldBe RecommendationBasis.PURCHASED_CATEGORY
            others.items.isEmpty() shouldBe true
        }

        test("가게 시드는 처음부터 모든 영역을 보여 준다") {
            val shop = DemoCommerceApi(InMemoryKeyValueStore(), { START }) { DemoFixture.BUYER }
            val promotions = shop.promotions()
            promotions.strip?.title shouldBe "마우스 주간 · Akzent 무선은 한 대만 담아도 배송비가 없습니다"
            val bannered = DemoDisplaySeed.EXHIBITIONS.filter { it.banner != null }
            promotions.banners.map { it.title } shouldBe bannered.map { it.title }
            promotions.banners.all { it.imageUrl != null && it.linkUrl != null } shouldBe true
            val exhibitions = shop.exhibitions()
            exhibitions.map { it.title } shouldBe listOf("Kadenz 출시 기념전", "마우스 주간", "방송 시작 세트", "화이트 에디션")
            exhibitions.all { it.products.size == DisplayRules.EXHIBITION_PREVIEW_PRODUCTS } shouldBe true
            shop.exhibition(exhibitions.first().exhibitionId).products.size shouldBe 12
            shop.popularRanking().size shouldBe DisplayRules.RANKING_SIZE_DEFAULT
            shop.popularRanking().first().product.name shouldBe "Takt Kadenz TKL 리니어"
            (shop.realtimeRanking().size >= 5) shouldBe true
            shop.recommendations().basis shouldBe RecommendationBasis.POPULAR
            val seeded = DemoSeed.state(START)
            seeded.exhibitions.size shouldBe DemoDisplaySeed.EXHIBITIONS.size
            seeded.promotions.size shouldBe DemoDisplaySeed.STRIPS.size + bannered.size
            (seeded.orders.isEmpty() && seeded.purchases.isEmpty()) shouldBe true
        }
    }

    private fun storedState(): DemoState = DemoStore(demo.storage).load() ?: error("저장본이 없다")

    private companion object {
        const val HOUR = 60 * MINUTE
        const val MANDARIN = "P0003"
        const val COFFEE = "P0005"
        const val RED_APPLE = "P0018"
    }
}
