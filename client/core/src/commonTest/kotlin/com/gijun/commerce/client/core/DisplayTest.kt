package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.BucketGranularity
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.api.UnconnectedDisplayApi
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.rule.BucketSale
import com.gijun.commerce.client.core.rule.BucketSlot
import com.gijun.commerce.client.core.rule.DisplayField
import com.gijun.commerce.client.core.rule.DisplayFormRules
import com.gijun.commerce.client.core.rule.DisplayVisibility
import com.gijun.commerce.client.core.rule.ExhibitionForm
import com.gijun.commerce.client.core.rule.PromotionForm
import com.gijun.commerce.client.core.rule.Purchase
import com.gijun.commerce.client.core.rule.Recommendation
import com.gijun.commerce.client.core.rule.SalesRanking
import com.gijun.commerce.client.core.rule.SalesWindow
import com.gijun.commerce.client.core.state.Load
import com.gijun.commerce.client.core.gateway.GatewayCommerceApi
import com.gijun.commerce.client.core.text.GatewayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DisplayTest {
    @Test
    fun visibleOnlyWhenPublishedAndInsideThePeriod() {
        assertTrue(DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, START, END, START))
        assertTrue(DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, START, END, END - 1))
        assertFalse(DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, START, END, START - 1))
        assertFalse(DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, START, END, END))
        assertFalse(DisplayVisibility.isVisible(DisplayStatus.DRAFT, START, END, START))
        assertFalse(DisplayVisibility.isVisible(DisplayStatus.ENDED, START, END, START))
    }

    @Test
    fun statusMovesForwardOnly() {
        assertTrue(DisplayVisibility.canPublish(DisplayStatus.DRAFT))
        assertFalse(DisplayVisibility.canPublish(DisplayStatus.PUBLISHED))
        assertFalse(DisplayVisibility.canPublish(DisplayStatus.ENDED))
        assertTrue(DisplayVisibility.canEnd(DisplayStatus.DRAFT))
        assertTrue(DisplayVisibility.canEnd(DisplayStatus.PUBLISHED))
        assertFalse(DisplayVisibility.canEnd(DisplayStatus.ENDED))
        assertTrue(DisplayVisibility.isPeriodEnded(END, END))
        assertFalse(DisplayVisibility.isPeriodEnded(END, END - 1))
    }

    @Test
    fun ordersByDisplayOrderThenLaterStartThenId() {
        val rows = listOf(Triple("d", 5, 100L), Triple("c", 1, 100L), Triple("b", 1, 200L), Triple("a", 1, 100L))
        val ordered = DisplayVisibility.ordered(rows, { it.second }, { it.third }, { it.first })
        assertEquals(listOf("b", "a", "c", "d"), ordered.map { it.first })
    }

    @Test
    fun bucketsAreFlooredFromThePaidTime() {
        val paidAt = HOUR_START + 17 * MINUTE + 42_000
        assertEquals(
            listOf(BucketSlot(BucketGranularity.MINUTE, HOUR_START + 17 * MINUTE), BucketSlot(BucketGranularity.HOUR, HOUR_START)),
            SalesWindow.bucketsOf(paidAt),
        )
        assertEquals(SalesWindow.bucketsOf(paidAt), SalesWindow.bucketsOf(paidAt + 1))
    }

    @Test
    fun windowsHoldSixtyMinuteBucketsAnd168HourBuckets() {
        val now = HOUR_START + 30 * MINUTE + 5_000
        val realtime = SalesWindow.windowOf(BucketGranularity.MINUTE, now)
        assertEquals(HOUR_START + 30 * MINUTE, realtime.last)
        assertEquals(HOUR_START - 29 * MINUTE, realtime.first)
        assertEquals(DisplayRules.REALTIME_WINDOW_MINUTES.toLong(), (realtime.last - realtime.first) / MINUTE + 1)
        val popular = SalesWindow.windowOf(BucketGranularity.HOUR, now)
        assertEquals(HOUR_START, popular.last)
        assertEquals(HOUR_START - 167 * HOUR, popular.first)
    }

    @Test
    fun sweepKeepsLongerThanTheWindow() {
        val now = HOUR_START + 30 * MINUTE + 5_000
        assertEquals(HOUR_START + 30 * MINUTE - 2 * HOUR, SalesWindow.sweepCutoff(BucketGranularity.MINUTE, now))
        assertEquals(HOUR_START - 8 * 24 * HOUR, SalesWindow.sweepCutoff(BucketGranularity.HOUR, now))
        assertTrue(SalesWindow.sweepCutoff(BucketGranularity.MINUTE, now) < SalesWindow.windowOf(BucketGranularity.MINUTE, now).first)
        assertTrue(SalesWindow.sweepCutoff(BucketGranularity.HOUR, now) < SalesWindow.windowOf(BucketGranularity.HOUR, now).first)
    }

    @Test
    fun ranksByQuantityThenLatestBucketThenProductId() {
        val window = 0L..10L
        val sales =
            listOf(
                BucketSale("P0003", 1, 2),
                BucketSale("P0003", 4, 3),
                BucketSale("P0001", 2, 5),
                BucketSale("P0002", 9, 5),
                BucketSale("P0005", 2, 1),
                BucketSale("P0004", 2, 1),
                BucketSale("P0009", 11, 99),
            )
        assertEquals(listOf("P0002", "P0003", "P0001", "P0004", "P0005"), SalesRanking.rank(sales, window))
        assertEquals(emptyList(), SalesRanking.rank(emptyList(), window))
    }

    @Test
    fun recommendsPopularWhenThereIsNoPurchaseOrNoKnownCategory() {
        val overall = listOf("P0001", "P0002", "P0003")
        val none = Recommendation.recommend(emptyList(), emptyList(), overall, 2)
        assertFalse(none.fromPurchasedCategory)
        assertEquals(listOf("P0001", "P0002"), none.productIds)
        val unknown = Recommendation.recommend(listOf(Purchase("P0001", null, 10)), emptyList(), overall, 5)
        assertFalse(unknown.fromPurchasedCategory)
        assertEquals(listOf("P0002", "P0003"), unknown.productIds)
    }

    @Test
    fun recommendsCategoryRankingWithoutBoughtThenFillsFromOverall() {
        val purchases = listOf(Purchase("P0001", "C0003", 10))
        val picked = Recommendation.recommend(purchases, listOf("P0001", "P0002"), listOf("P0005", "P0002", "P0001", "P0006"), 3)
        assertTrue(picked.fromPurchasedCategory)
        assertEquals(listOf("P0002", "P0005", "P0006"), picked.productIds)
        val short = Recommendation.recommend(purchases, listOf("P0001"), listOf("P0001"), 3)
        assertTrue(short.fromPurchasedCategory)
        assertEquals(emptyList(), short.productIds)
    }

    @Test
    fun memberCategoriesAreTheFiveMostRecentlyBought() {
        val purchases = (1..7).map { Purchase("P000$it", "C000$it", it.toLong()) } + Purchase("P0008", null, 99) + Purchase("P0009", "C0007", 50)
        assertEquals(listOf("C0007", "C0006", "C0005", "C0004", "C0003"), Recommendation.memberCategories(purchases))
    }

    @Test
    fun promotionFormRequiresImageOnlyForBanner() {
        val banner = PromotionForm(PromotionPlacement.BANNER, "키보드 주간", startsAtMillis = START, endsAtMillis = END)
        assertEquals(setOf(DisplayField.IMAGE_URL), banner.problems)
        assertNull(banner.toRequest())
        assertEquals(emptySet(), banner.copy(placement = PromotionPlacement.STRIP).problems)
        val filled = banner.copy(title = "  키보드 주간  ", imageUrl = "/images/banners/keyboard-week.webp", displayOrder = " 7 ")
        val request = assertNotNull(filled.toRequest())
        assertEquals("키보드 주간", request.title)
        assertEquals(7, request.displayOrder)
        assertNull(request.linkUrl)
    }

    @Test
    fun formsRejectBadTitlePeriodOrderAndLink() {
        val form = PromotionForm(PromotionPlacement.STRIP, " ", linkUrl = "exhibitions/1", startsAtMillis = END, endsAtMillis = END, displayOrder = "1000")
        assertEquals(setOf(DisplayField.TITLE, DisplayField.LINK_URL, DisplayField.ENDS_AT, DisplayField.DISPLAY_ORDER), form.problems)
        assertEquals(setOf(DisplayField.STARTS_AT, DisplayField.ENDS_AT), DisplayFormRules.periodProblems(null, null))
        assertEquals(DisplayRules.DISPLAY_ORDER_DEFAULT, DisplayFormRules.displayOrder(""))
        assertNull(DisplayFormRules.displayOrder("-1"))
        assertNull(DisplayFormRules.displayOrder("일"))
        assertFalse(DisplayRules.isTitle("가".repeat(DisplayRules.TITLE_MAX_LENGTH + 1)))
        assertTrue(DisplayRules.isTitle("가".repeat(DisplayRules.TITLE_MAX_LENGTH)))
    }

    @Test
    fun exhibitionFormKeepsOneToTwentyOrderedProducts() {
        val empty = ExhibitionForm("조립 PC 입문", startsAtMillis = START, endsAtMillis = END)
        assertEquals(setOf(DisplayField.PRODUCTS), empty.problems)
        val three = empty.add("P0001").add("P0002").add("P0001").add("P0003")
        assertEquals(listOf("P0001", "P0002", "P0003"), three.productIds)
        assertEquals(listOf("P0002", "P0001", "P0003"), three.move("P0001", 1).productIds)
        assertEquals(three.productIds, three.move("P0001", -1).productIds)
        assertEquals(listOf("P0001", "P0003"), three.remove("P0002").productIds)
        assertEquals(three.productIds, assertNotNull(three.toRequest()).productIds)
        val full = (1..DisplayRules.EXHIBITION_PRODUCTS_MAX).fold(empty) { form, index -> form.add("P" + (1000 + index)) }
        assertFalse(full.canAddProduct)
        assertEquals(full, full.add("P9999"))
        assertFalse(DisplayRules.isExhibitionProducts(full.productIds + "P9999"))
        assertFalse(DisplayRules.isExhibitionProducts(listOf("P0001", "P0001")))
    }

    @Test
    fun mainIsTheFirstScreenAndProductsMovedAside() {
        assertEquals(Route.Main, Route.parse("/"))
        assertEquals(Route.Products, Route.parse(Route.PRODUCTS_URL + "?q=ssd"))
        assertEquals(Route.Exhibition(EXHIBITION_ID), Route.parse(Route.exhibitionUrl(EXHIBITION_ID)))
        assertEquals(Route.NotFound("/exhibitions/1"), Route.parse("/exhibitions/1"))
        assertFalse(Route.Main.requiresLogin)
        assertFalse(Route.Exhibition(EXHIBITION_ID).requiresLogin)
        assertEquals(Route.Admin(AdminSection.PROMOTIONS), Route.parse(AdminSection.PROMOTIONS.url))
        assertEquals(Route.Admin(AdminSection.EXHIBITIONS), Route.parse(AdminSection.EXHIBITIONS.url))
        val params = AdminDisplayParams(DisplayStatus.DRAFT)
        assertEquals("/admin/exhibitions?status=DRAFT", params.toUrl(AdminSection.EXHIBITIONS))
        assertEquals(params, AdminDisplayParams.parse("?status=DRAFT"))
        assertEquals(AdminDisplayParams(), AdminDisplayParams.parse("?status=draft"))
    }

    @Test
    fun unconnectedBackendSaysSoInEveryArea() =
        runTest {
            val failed = Load.of { UnconnectedDisplayApi.promotions() }
            assertEquals(GatewayText.NOT_CONNECTED, (failed as Load.Failed).message)
            assertEquals(GatewayCommerceApi.NOT_CONNECTED, (failed.cause as ApiException).code)
            assertEquals(GatewayText.NOT_CONNECTED, (Load.of { UnconnectedDisplayApi.realtimeRanking() } as Load.Failed).message)
            assertEquals(GatewayText.NOT_CONNECTED, (Load.of { UnconnectedDisplayApi.adminExhibitions() } as Load.Failed).message)
        }

    private companion object {
        const val MINUTE = SalesWindow.MILLIS_PER_MINUTE
        const val HOUR = SalesWindow.MILLIS_PER_HOUR
        const val HOUR_START = 1_800_000_000_000L
        const val START = HOUR_START
        const val END = HOUR_START + HOUR
        const val EXHIBITION_ID = "00000000-0000-4000-8000-000000000001"
    }
}
