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
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class DisplayTest : FunSpec() {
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

    init {
        isolationMode = IsolationMode.InstancePerRoot

        test("행사는 공개부터 끝날 때까지만 보인다") {
            val created = demo.asAdmin { api.createPromotion(banner("  키보드 주간  ")) }
            created.status shouldBe DisplayStatus.DRAFT
            created.title shouldBe "키보드 주간"
            created.visible shouldBe false
            api.promotions().banners.isEmpty() shouldBe true

            val shown = demo.asAdmin { api.publishPromotion(created.promotionId) }
            shown.status shouldBe DisplayStatus.PUBLISHED
            shown.visible shouldBe true
            shown.publishedAtMillis shouldBe demo.now
            api.promotions().banners.map { it.promotionId } shouldBe listOf(created.promotionId)
            api.promotions().strip shouldBe null

            demo.advance(MINUTE)
            val ended = demo.asAdmin { api.endPromotion(created.promotionId) }
            ended.status shouldBe DisplayStatus.ENDED
            ended.endedAtMillis shouldBe demo.now
            api.promotions().banners.isEmpty() shouldBe true

            demo.advance(MINUTE)
            val again = demo.asAdmin { api.endPromotion(created.promotionId) }
            again.endedAtMillis shouldBe ended.endedAtMillis
            assertApiError(ApiErrorCode.INVALID_PROMOTION_STATE) { demo.asAdmin { api.publishPromotion(created.promotionId) } }
        }

        test("기간은 상태를 바꾸지 않고 보일지를 정한다") {
            val scheduled = published(banner("예약 공개", startsIn = HOUR, lasts = HOUR))
            api.promotions().banners.isEmpty() shouldBe true
            demo.advance(HOUR)
            api.promotions().banners.map { it.promotionId } shouldBe listOf(scheduled)
            demo.advance(HOUR - 1)
            api.promotions().banners.size shouldBe 1
            demo.advance(1)
            api.promotions().banners.isEmpty() shouldBe true
            val row = demo.asAdmin { api.adminPromotions().items.single() }
            row.status shouldBe DisplayStatus.PUBLISHED
            row.visible shouldBe false
        }

        test("DRAFT 는 버릴 수 있고 기간이 지난 것은 공개할 수 없다") {
            val draft = demo.asAdmin { api.createPromotion(banner("버릴 초안")) }
            demo.asAdmin { api.endPromotion(draft.promotionId) }.status shouldBe DisplayStatus.ENDED
            val late = demo.asAdmin { api.createPromotion(banner("지난 행사", startsIn = -DAY, lasts = HOUR)) }
            assertApiError(ApiErrorCode.DISPLAY_PERIOD_ENDED) { demo.asAdmin { api.publishPromotion(late.promotionId) } }
            assertApiError(ApiErrorCode.PROMOTION_NOT_FOUND) { demo.asAdmin { api.publishPromotion(MISSING_ID) } }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.publishPromotion("1") } }
        }

        test("행사 요청은 검증된다") {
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
            strip.imageUrl shouldBe null
            assertStatusError(ApiException.FORBIDDEN) { api.createPromotion(good) }
            assertStatusError(ApiException.FORBIDDEN) { api.adminPromotions() }
            demo.user = null
            assertStatusError(ApiException.UNAUTHORIZED) { api.createPromotion(good) }
            api.promotions().banners.isEmpty() shouldBe true
        }

        test("공개 목록은 전시 순서와 개수 한도를 따른다") {
            val late = published(banner("순서 5 늦게 시작", startsIn = -MINUTE, displayOrder = 5))
            val early = published(banner("순서 5 먼저 시작", startsIn = -HOUR, displayOrder = 5))
            val first = published(banner("순서 1", displayOrder = 1))
            repeat(4) { published(banner("순서 9-$it", displayOrder = 9)) }
            val banners = api.promotions().banners
            banners.size shouldBe DisplayRules.VISIBLE_BANNER_LIMIT
            banners.take(3).map { it.promotionId } shouldBe listOf(first, late, early)

            val stripB = published(banner("띠 뒤", displayOrder = 2, placement = PromotionPlacement.STRIP))
            val stripA = published(banner("띠 앞", displayOrder = 1, placement = PromotionPlacement.STRIP))
            api.promotions().strip?.promotionId shouldBe stripA
            demo.asAdmin { api.endPromotion(stripA) }
            api.promotions().strip?.promotionId shouldBe stripB
        }

        test("관리자 목록은 최신순으로 넘기고 상태로 거른다") {
            val ids =
                (1..5).map { index ->
                    demo.advance(MINUTE)
                    demo.asAdmin { api.createPromotion(banner("행사 $index")).promotionId }
                }
            demo.asAdmin { api.publishPromotion(ids[0]) }
            val firstPage = demo.asAdmin { api.adminPromotions(AdminDisplayQuery(size = 2)) }
            firstPage.items.map { it.promotionId } shouldBe ids.reversed().take(2)
            val secondPage = demo.asAdmin { api.adminPromotions(AdminDisplayQuery(size = 2, cursor = firstPage.nextCursor)) }
            secondPage.items.map { it.promotionId } shouldBe ids.reversed().drop(2).take(2)
            val drafts = demo.asAdmin { api.adminPromotions(AdminDisplayQuery(DisplayStatus.DRAFT)) }
            drafts.items.size shouldBe 4
            drafts.nextCursor shouldBe null
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.adminPromotions(AdminDisplayQuery(size = 51)) } }
            assertApiError(ApiErrorCode.INVALID_REQUEST) { demo.asAdmin { api.adminPromotions(AdminDisplayQuery(cursor = "x")) } }
        }

        test("기획전은 전시할 수 있는 상품을 순서대로 담는다") {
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
            created.status shouldBe DisplayStatus.DRAFT
            created.products.map { it.productId } shouldBe picked
            api.exhibitions().isEmpty() shouldBe true
            assertApiError(ApiErrorCode.EXHIBITION_NOT_FOUND) { api.exhibition(created.exhibitionId) }
            demo.asAdmin { api.adminExhibition(created.exhibitionId) }.products.map { it.productId } shouldBe picked

            demo.asAdmin { api.publishExhibition(created.exhibitionId) }
            val listed = api.exhibitions().single()
            listed.products.map { it.productId } shouldBe picked.take(DisplayRules.EXHIBITION_PREVIEW_PRODUCTS)
            val detail = api.exhibition(created.exhibitionId)
            detail.products.map { it.productId } shouldBe picked
            detail.products.first().price shouldBe api.product(picked.first()).price

            assertApiError(ApiErrorCode.INVALID_EXHIBITION_STATE) { demo.asAdmin { api.publishExhibition(created.exhibitionId) } }
            demo.asAdmin { api.endExhibition(created.exhibitionId) }
            api.exhibitions().isEmpty() shouldBe true
            assertApiError(ApiErrorCode.EXHIBITION_NOT_FOUND) { api.exhibition(created.exhibitionId) }
            val row = demo.asAdmin { api.adminExhibitions(AdminDisplayQuery(DisplayStatus.ENDED)).items.single() }
            row.productCount shouldBe picked.size
            demo.asAdmin { api.endExhibition(created.exhibitionId) }.status shouldBe DisplayStatus.ENDED
        }

        test("보이는 기획전은 전시 순서로 다섯 개만 나온다") {
            val ids =
                (6 downTo 1).map { order ->
                    demo.asAdmin { api.publishExhibition(api.createExhibition(exhibition("기획전 $order", displayOrder = order)).exhibitionId).exhibitionId }
                }
            val late = demo.asAdmin { api.createExhibition(exhibition("지난 기획전", startsIn = -DAY, lasts = HOUR)) }
            assertApiError(ApiErrorCode.DISPLAY_PERIOD_ENDED) { demo.asAdmin { api.publishExhibition(late.exhibitionId) } }
            api.exhibitions().map { it.exhibitionId } shouldBe ids.reversed().take(DisplayRules.VISIBLE_EXHIBITION_LIMIT)
        }
    }

    private companion object {
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR
        const val MISSING_ID = "00000000-0000-4000-8000-999999999999"
    }
}
