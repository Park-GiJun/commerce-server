package com.gijun.commerce.client.demo

import com.gijun.commerce.client.contract.ApiErrorCode
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.NewExhibition
import com.gijun.commerce.client.core.model.NewPromotion
import com.gijun.commerce.client.demo.DemoFixture.Companion.APPLE
import com.gijun.commerce.client.demo.DemoFixture.Companion.DRAFT
import com.gijun.commerce.client.demo.DemoFixture.Companion.MINUTE
import com.gijun.commerce.client.demo.DemoFixture.Companion.PEAR
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DisplayTest {
    private val demo = DemoFixture()
    private val api = demo.api

    private fun banner(
        title: String,
        startsIn: Long = -HOUR,
        lasts: Long = DAY,
        displayOrder: Int = 0,
        placement: PromotionPlacement = PromotionPlacement.BANNER,
    ) = NewPromotion(
        placement = placement,
        title = title,
        startsAtMillis = demo.now + startsIn,
        endsAtMillis = demo.now + startsIn + lasts,
        imageUrl = FixtureCatalog.IMAGE.takeIf { placement == PromotionPlacement.BANNER },
        displayOrder = displayOrder,
    )

    private fun exhibition(
        title: String,
        productIds: List<String> = listOf(APPLE, PEAR),
        startsIn: Long = -HOUR,
        lasts: Long = DAY,
        displayOrder: Int = 0,
    ) = NewExhibition(title, "설명", demo.now + startsIn, demo.now + startsIn + lasts, productIds, displayOrder)

    private suspend fun published(request: NewPromotion): String =
        demo.asAdmin { api.publishPromotion(api.createPromotion(request).promotionId).promotionId }

    @Test
    fun promotionIsVisibleOnlyBetweenPublishAndEnd() =
        runTest {
            val created = demo.asAdmin { api.createPromotion(banner("  키보드 주간  ")) }
            assertEquals(DisplayStatus.DRAFT, created.status)
            assertEquals("키보드 주간", created.title)
            assertFalse(created.visible)
            assertTrue(api.promotions().banners.isEmpty())

            val shown = demo.asAdmin { api.publishPromotion(created.promotionId) }
            assertEquals(DisplayStatus.PUBLISHED, shown.status)
            assertTrue(shown.visible)
            assertEquals(demo.now, shown.publishedAtMillis)
            assertEquals(listOf(created.promotionId), api.promotions().banners.map { it.promotionId })
            assertNull(api.promotions().strip)

            demo.advance(MINUTE)
            val ended = demo.asAdmin { api.endPromotion(created.promotionId) }
            assertEquals(DisplayStatus.ENDED, ended.status)
            assertEquals(demo.now, ended.endedAtMillis)
            assertTrue(api.promotions().banners.isEmpty())

            demo.advance(MINUTE)
            val again = demo.asAdmin { api.endPromotion(created.promotionId) }
            assertEquals(ended.endedAtMillis, again.endedAtMillis)
            assertApiError(ApiErrorCode.INVALID_PROMOTION_STATE) { demo.asAdmin { api.publishPromotion(created.promotionId) } }
        }

    @Test
    fun periodDecidesVisibilityWithoutChangingStatus() =
        runTest {
            val scheduled = published(banner("예약 공개", startsIn = HOUR, lasts = HOUR))
            assertTrue(api.promotions().banners.isEmpty())
            demo.advance(HOUR)
            assertEquals(listOf(scheduled), api.promotions().banners.map { it.promotionId })
            demo.advance(HOUR - 1)
            assertEquals(1, api.promotions().banners.size)
            demo.advance(1)
            assertTrue(api.promotions().banners.isEmpty())
            val row = demo.asAdmin { api.adminPromotions().items.single() }
            assertEquals(DisplayStatus.PUBLISHED, row.status)
            assertFalse(row.visible)
        }

    @Test
    fun draftCanBeDiscardedAndPastPeriodCannotBePublished() =
        runTest {
            val draft = demo.asAdmin { api.createPromotion(banner("버릴 초안")) }
            assertEquals(DisplayStatus.ENDED, demo.asAdmin { api.endPromotion(draft.promotionId) }.status)
            val late = demo.asAdmin { api.createPromotion(banner("지난 행사", startsIn = -DAY, lasts = HOUR)) }
            assertApiError(ApiErrorCode.DISPLAY_PERIOD_ENDED) { demo.asAdmin { api.publishPromotion(late.promotionId) } }
            assertApiError(ApiErrorCode.PROMOTION_NOT_FOUND) { demo.asAdmin { api.publishPromotion(MISSING_ID) } }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.publishPromotion("1") } }
        }

    @Test
    fun promotionRequestsAreValidated() =
        runTest {
            val good = banner("배너")
            listOf(
                good.copy(imageUrl = null),
                good.copy(title = " "),
                good.copy(title = "가".repeat(DisplayRules.TITLE_MAX_LENGTH + 1)),
                good.copy(endsAtMillis = good.startsAtMillis),
                good.copy(displayOrder = DisplayRules.DISPLAY_ORDER_MAX + 1),
                good.copy(linkUrl = "exhibitions/1"),
                good.copy(imageUrl = "banner.png"),
            ).forEach { bad -> assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.createPromotion(bad) } } }
            val strip = demo.asAdmin { api.createPromotion(banner("띠", placement = PromotionPlacement.STRIP)) }
            assertNull(strip.imageUrl)
            assertStatusError(ApiException.FORBIDDEN) { api.createPromotion(good) }
            assertStatusError(ApiException.FORBIDDEN) { api.adminPromotions() }
            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.createPromotion(good) }
            assertTrue(api.promotions().banners.isEmpty())
        }

    @Test
    fun publicListsFollowDisplayOrderAndLimits() =
        runTest {
            val late = published(banner("순서 5 늦게 시작", startsIn = -MINUTE, displayOrder = 5))
            val early = published(banner("순서 5 먼저 시작", startsIn = -HOUR, displayOrder = 5))
            val first = published(banner("순서 1", displayOrder = 1))
            repeat(4) { published(banner("순서 9-$it", displayOrder = 9)) }
            val banners = api.promotions().banners
            assertEquals(DisplayRules.VISIBLE_BANNER_LIMIT, banners.size)
            assertEquals(listOf(first, late, early), banners.take(3).map { it.promotionId })

            val stripB = published(banner("띠 뒤", displayOrder = 2, placement = PromotionPlacement.STRIP))
            val stripA = published(banner("띠 앞", displayOrder = 1, placement = PromotionPlacement.STRIP))
            assertEquals(stripA, api.promotions().strip?.promotionId)
            demo.asAdmin { api.endPromotion(stripA) }
            assertEquals(stripB, api.promotions().strip?.promotionId)
        }

    @Test
    fun adminListsPageNewestFirstAndFilterByStatus() =
        runTest {
            val ids =
                (1..5).map { index ->
                    demo.advance(MINUTE)
                    demo.asAdmin { api.createPromotion(banner("행사 $index")).promotionId }
                }
            demo.asAdmin { api.publishPromotion(ids[0]) }
            val firstPage = demo.asAdmin { api.adminPromotions(AdminDisplayQuery(size = 2)) }
            assertEquals(ids.reversed().take(2), firstPage.items.map { it.promotionId })
            val secondPage = demo.asAdmin { api.adminPromotions(AdminDisplayQuery(size = 2, cursor = firstPage.nextCursor)) }
            assertEquals(ids.reversed().drop(2).take(2), secondPage.items.map { it.promotionId })
            val drafts = demo.asAdmin { api.adminPromotions(AdminDisplayQuery(DisplayStatus.DRAFT)) }
            assertEquals(4, drafts.items.size)
            assertNull(drafts.nextCursor)
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.adminPromotions(AdminDisplayQuery(size = 51)) } }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.adminPromotions(AdminDisplayQuery(cursor = "x")) } }
        }

    @Test
    fun exhibitionHoldsOrderedDisplayableProducts() =
        runTest {
            val many = api.allProducts().map { it.productId }
            assertApiError(ApiErrorCode.PRODUCT_NOT_DISPLAYABLE) { demo.asAdmin { api.createExhibition(exhibition("공개 전 포함", listOf(APPLE, DRAFT))) } }
            assertApiError(ApiErrorCode.PRODUCT_NOT_DISPLAYABLE) { demo.asAdmin { api.createExhibition(exhibition("없는 상품", listOf("P9999"))) } }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.createExhibition(exhibition("겹침", listOf(APPLE, APPLE))) } }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.createExhibition(exhibition("빈 묶음", emptyList())) } }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.createExhibition(exhibition("많음", many.take(21))) } }
            assertApiError(ApiErrorCode.INVALID_REQUEST) {
                demo.asAdmin { api.createExhibition(exhibition("긴 설명").copy(description = "가".repeat(DisplayRules.DESCRIPTION_MAX_LENGTH + 1))) }
            }

            val picked = many.take(6).reversed()
            val created = demo.asAdmin { api.createExhibition(exhibition("과일 모음", picked)) }
            assertEquals(DisplayStatus.DRAFT, created.status)
            assertEquals(picked, created.products.map { it.productId })
            assertTrue(api.exhibitions().isEmpty())
            assertApiError(ApiErrorCode.EXHIBITION_NOT_FOUND) { api.exhibition(created.exhibitionId) }
            assertEquals(picked, demo.asAdmin { api.adminExhibition(created.exhibitionId) }.products.map { it.productId })

            demo.asAdmin { api.publishExhibition(created.exhibitionId) }
            val listed = api.exhibitions().single()
            assertEquals(picked.take(DisplayRules.EXHIBITION_PREVIEW_PRODUCTS), listed.products.map { it.productId })
            val detail = api.exhibition(created.exhibitionId)
            assertEquals(picked, detail.products.map { it.productId })
            assertEquals(api.product(picked.first()).price, detail.products.first().price)

            assertApiError(ApiErrorCode.INVALID_EXHIBITION_STATE) { demo.asAdmin { api.publishExhibition(created.exhibitionId) } }
            demo.asAdmin { api.endExhibition(created.exhibitionId) }
            assertTrue(api.exhibitions().isEmpty())
            assertApiError(ApiErrorCode.EXHIBITION_NOT_FOUND) { api.exhibition(created.exhibitionId) }
            val row = demo.asAdmin { api.adminExhibitions(AdminDisplayQuery(DisplayStatus.ENDED)).items.single() }
            assertEquals(picked.size, row.productCount)
            assertEquals(DisplayStatus.ENDED, demo.asAdmin { api.endExhibition(created.exhibitionId) }.status)
        }

    @Test
    fun onlyFiveVisibleExhibitionsAreListedInDisplayOrder() =
        runTest {
            val ids =
                (6 downTo 1).map { order ->
                    demo.asAdmin { api.publishExhibition(api.createExhibition(exhibition("기획전 $order", displayOrder = order)).exhibitionId).exhibitionId }
                }
            val late = demo.asAdmin { api.createExhibition(exhibition("지난 기획전", startsIn = -DAY, lasts = HOUR)) }
            assertApiError(ApiErrorCode.DISPLAY_PERIOD_ENDED) { demo.asAdmin { api.publishExhibition(late.exhibitionId) } }
            assertEquals(ids.reversed().take(DisplayRules.VISIBLE_EXHIBITION_LIMIT), api.exhibitions().map { it.exhibitionId })
        }

    private companion object {
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR
        const val MISSING_ID = "00000000-0000-4000-8000-999999999999"
    }
}
