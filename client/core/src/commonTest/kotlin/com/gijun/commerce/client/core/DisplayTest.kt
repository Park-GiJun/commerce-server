package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.BucketGranularity
import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.contract.DisplayStatus
import com.gijun.commerce.client.contract.PromotionPlacement
import com.gijun.commerce.client.core.api.ApiException
import com.gijun.commerce.client.core.api.UnconnectedDisplayApi
import com.gijun.commerce.client.core.gateway.GatewayCommerceApi
import com.gijun.commerce.client.core.nav.AdminDisplayParams
import com.gijun.commerce.client.core.nav.AdminSection
import com.gijun.commerce.client.core.nav.RankingKind
import com.gijun.commerce.client.core.nav.RankingParams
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
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.GatewayText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class DisplayTest : FunSpec() {
    init {
        test("공개 상태이고 기간 안일 때만 보인다") {
            DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, START, END, START) shouldBe true
            DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, START, END, END - 1) shouldBe true
            DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, START, END, START - 1) shouldBe false
            DisplayVisibility.isVisible(DisplayStatus.PUBLISHED, START, END, END) shouldBe false
            DisplayVisibility.isVisible(DisplayStatus.DRAFT, START, END, START) shouldBe false
            DisplayVisibility.isVisible(DisplayStatus.ENDED, START, END, START) shouldBe false
        }

        test("상태는 앞으로만 간다") {
            DisplayVisibility.canPublish(DisplayStatus.DRAFT) shouldBe true
            DisplayVisibility.canPublish(DisplayStatus.PUBLISHED) shouldBe false
            DisplayVisibility.canPublish(DisplayStatus.ENDED) shouldBe false
            DisplayVisibility.canEnd(DisplayStatus.DRAFT) shouldBe true
            DisplayVisibility.canEnd(DisplayStatus.PUBLISHED) shouldBe true
            DisplayVisibility.canEnd(DisplayStatus.ENDED) shouldBe false
            DisplayVisibility.isPeriodEnded(END, END) shouldBe true
            DisplayVisibility.isPeriodEnded(END, END - 1) shouldBe false
        }

        test("전시 순서, 늦은 시작, 번호 순으로 늘어놓는다") {
            val rows = listOf(Triple("d", 5, 100L), Triple("c", 1, 100L), Triple("b", 1, 200L), Triple("a", 1, 100L))
            val ordered = DisplayVisibility.ordered(rows, { it.second }, { it.third }, { it.first })
            ordered.map { it.first } shouldBe listOf("b", "a", "c", "d")
        }

        test("버킷은 결제 시각을 내림해서 정한다") {
            val paidAt = HOUR_START + 17 * MINUTE + 42_000
            SalesWindow.bucketsOf(paidAt) shouldBe listOf(BucketSlot(BucketGranularity.MINUTE, HOUR_START + 17 * MINUTE), BucketSlot(BucketGranularity.HOUR, HOUR_START))
            SalesWindow.bucketsOf(paidAt + 1) shouldBe SalesWindow.bucketsOf(paidAt)
        }

        test("창은 분 버킷 60개와 시간 버킷 168개다") {
            val now = HOUR_START + 30 * MINUTE + 5_000
            val realtime = SalesWindow.windowOf(BucketGranularity.MINUTE, now)
            realtime.last shouldBe HOUR_START + 30 * MINUTE
            realtime.first shouldBe HOUR_START - 29 * MINUTE
            (realtime.last - realtime.first) / MINUTE + 1 shouldBe DisplayRules.REALTIME_WINDOW_MINUTES.toLong()
            val popular = SalesWindow.windowOf(BucketGranularity.HOUR, now)
            popular.last shouldBe HOUR_START
            popular.first shouldBe HOUR_START - 167 * HOUR
        }

        test("청소는 창보다 오래 남긴다") {
            val now = HOUR_START + 30 * MINUTE + 5_000
            SalesWindow.sweepCutoff(BucketGranularity.MINUTE, now) shouldBe HOUR_START + 30 * MINUTE - 2 * HOUR
            SalesWindow.sweepCutoff(BucketGranularity.HOUR, now) shouldBe HOUR_START - 8 * 24 * HOUR
            (SalesWindow.sweepCutoff(BucketGranularity.MINUTE, now) < SalesWindow.windowOf(BucketGranularity.MINUTE, now).first) shouldBe true
            (SalesWindow.sweepCutoff(BucketGranularity.HOUR, now) < SalesWindow.windowOf(BucketGranularity.HOUR, now).first) shouldBe true
        }

        test("순위는 수량, 최근 버킷, 상품 번호 순이다") {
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
            SalesRanking.rank(sales, window) shouldBe listOf("P0002", "P0003", "P0001", "P0004", "P0005")
            SalesRanking.rank(emptyList(), window) shouldBe emptyList()
        }

        test("구매가 없거나 아는 분류가 없으면 인기 상품을 권한다") {
            val overall = listOf("P0001", "P0002", "P0003")
            val none = Recommendation.recommend(emptyList(), emptyList(), overall, 2)
            none.fromPurchasedCategory shouldBe false
            none.productIds shouldBe listOf("P0001", "P0002")
            val unknown = Recommendation.recommend(listOf(Purchase("P0001", null, 10)), emptyList(), overall, 5)
            unknown.fromPurchasedCategory shouldBe false
            unknown.productIds shouldBe listOf("P0002", "P0003")
        }

        test("산 상품을 뺀 분류 순위를 권하고 모자라면 전체 순위로 채운다") {
            val purchases = listOf(Purchase("P0001", "C0003", 10))
            val picked = Recommendation.recommend(purchases, listOf("P0001", "P0002"), listOf("P0005", "P0002", "P0001", "P0006"), 3)
            picked.fromPurchasedCategory shouldBe true
            picked.productIds shouldBe listOf("P0002", "P0005", "P0006")
            val short = Recommendation.recommend(purchases, listOf("P0001"), listOf("P0001"), 3)
            short.fromPurchasedCategory shouldBe true
            short.productIds shouldBe emptyList()
        }

        test("회원의 분류는 가장 최근에 산 다섯 개다") {
            val purchases = (1..7).map { Purchase("P000$it", "C000$it", it.toLong()) } + Purchase("P0008", null, 99) + Purchase("P0009", "C0007", 50)
            Recommendation.memberCategories(purchases) shouldBe listOf("C0007", "C0006", "C0005", "C0004", "C0003")
        }

        test("행사 폼은 배너일 때만 이미지가 있어야 한다") {
            val banner = PromotionForm(PromotionPlacement.BANNER, "키보드 주간", startsAtMillis = START, endsAtMillis = END)
            banner.problems shouldBe setOf(DisplayField.IMAGE_URL)
            banner.toRequest() shouldBe null
            banner.copy(placement = PromotionPlacement.STRIP).problems shouldBe emptySet()
            val filled = banner.copy(title = "  키보드 주간  ", imageUrl = "/images/banners/keyboard-week.webp", displayOrder = " 7 ")
            val request = filled.toRequest().shouldNotBeNull()
            request.title shouldBe "키보드 주간"
            request.displayOrder shouldBe 7
            request.linkUrl shouldBe null
        }

        test("폼은 잘못된 제목 · 기간 · 순서 · 링크를 받지 않는다") {
            val form = PromotionForm(PromotionPlacement.STRIP, " ", linkUrl = "exhibitions/1", startsAtMillis = END, endsAtMillis = END, displayOrder = "1000")
            form.problems shouldBe setOf(DisplayField.TITLE, DisplayField.LINK_URL, DisplayField.ENDS_AT, DisplayField.DISPLAY_ORDER)
            DisplayFormRules.periodProblems(null, null) shouldBe setOf(DisplayField.STARTS_AT, DisplayField.ENDS_AT)
            DisplayFormRules.displayOrder("") shouldBe DisplayRules.DISPLAY_ORDER_DEFAULT
            DisplayFormRules.displayOrder("-1") shouldBe null
            DisplayFormRules.displayOrder("일") shouldBe null
            DisplayRules.isTitle("가".repeat(DisplayRules.TITLE_MAX_LENGTH + 1)) shouldBe false
            DisplayRules.isTitle("가".repeat(DisplayRules.TITLE_MAX_LENGTH)) shouldBe true
        }

        test("기획전 폼은 순서 있는 상품 1~20개를 담는다") {
            val empty = ExhibitionForm("Kadenz 출시 기념전", startsAtMillis = START, endsAtMillis = END)
            empty.problems shouldBe setOf(DisplayField.PRODUCTS)
            val three = empty.add("P0001").add("P0002").add("P0001").add("P0003")
            three.productIds shouldBe listOf("P0001", "P0002", "P0003")
            three.move("P0001", 1).productIds shouldBe listOf("P0002", "P0001", "P0003")
            three.move("P0001", -1).productIds shouldBe three.productIds
            three.remove("P0002").productIds shouldBe listOf("P0001", "P0003")
            three.toRequest().shouldNotBeNull().productIds shouldBe three.productIds
            val full = (1..DisplayRules.EXHIBITION_PRODUCTS_MAX).fold(empty) { form, index -> form.add("P" + (1000 + index)) }
            full.canAddProduct shouldBe false
            full.add("P9999") shouldBe full
            DisplayRules.isExhibitionProducts(full.productIds + "P9999") shouldBe false
            DisplayRules.isExhibitionProducts(listOf("P0001", "P0001")) shouldBe false
        }

        test("메인이 첫 화면이고 상품 목록은 옆으로 옮겨졌다") {
            Route.parse("/") shouldBe Route.Main
            Route.parse(Route.PRODUCTS_URL + "?q=kadenz") shouldBe Route.Products
            Route.parse(Route.exhibitionUrl(EXHIBITION_ID)) shouldBe Route.Exhibition(EXHIBITION_ID)
            Route.parse("/exhibitions/1") shouldBe Route.NotFound("/exhibitions/1")
            Route.Main.requiresLogin shouldBe false
            Route.Exhibition(EXHIBITION_ID).requiresLogin shouldBe false
            Route.parse(AdminSection.PROMOTIONS.url) shouldBe Route.Admin(AdminSection.PROMOTIONS)
            Route.parse(AdminSection.EXHIBITIONS.url) shouldBe Route.Admin(AdminSection.EXHIBITIONS)
            val params = AdminDisplayParams(DisplayStatus.DRAFT)
            params.toUrl(AdminSection.EXHIBITIONS) shouldBe "/admin/exhibitions?status=DRAFT"
            AdminDisplayParams.parse("?status=DRAFT") shouldBe params
            AdminDisplayParams.parse("?status=draft") shouldBe AdminDisplayParams()
        }

        test("연결되지 않은 백엔드는 영역마다 그렇다고 알린다") {
            val failed = Load.of { UnconnectedDisplayApi.promotions() }
            (failed as Load.Failed).message shouldBe GatewayText.NOT_CONNECTED
            (failed.cause as ApiException).code shouldBe GatewayCommerceApi.NOT_CONNECTED
            (Load.of { UnconnectedDisplayApi.realtimeRanking() } as Load.Failed).message shouldBe GatewayText.NOT_CONNECTED
            (Load.of { UnconnectedDisplayApi.adminExhibitions() } as Load.Failed).message shouldBe GatewayText.NOT_CONNECTED
        }

        test("순위 주소는 고른 순위를 담고 인기상품이 기본이다") {
            RankingParams().toUrl() shouldBe Route.RANKINGS_URL
            RankingParams(RankingKind.REALTIME).toUrl() shouldBe "/rankings?kind=REALTIME"
            RankingParams.parse("?kind=REALTIME") shouldBe RankingParams(RankingKind.REALTIME)
            RankingParams.parse("?kind=nothing") shouldBe RankingParams(RankingKind.POPULAR)
            RankingParams.parse("") shouldBe RankingParams(RankingKind.POPULAR)
        }

        test("순위의 끝에는 50위까지인지 다 본 것인지 적는다") {
            DisplayText.rankingEnd(DisplayRules.RANKING_SIZE_MAX).contains("50위까지") shouldBe true
            DisplayText.rankingEnd(12).contains("12개") shouldBe true
        }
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
