package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.RecommendationBasis
import com.gijun.commerce.client.core.model.DisplayProduct
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.Promotion
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.model.Recommendations
import com.gijun.commerce.client.core.rule.EmailRules
import com.gijun.commerce.client.core.rule.MainDisplay
import com.gijun.commerce.client.core.state.Load
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ScreenRuleTest :
    FunSpec({
        val product = DisplayProduct("P-1", "기계식 키보드", 89_000)
        val strip = Promotion("PR-1", "무료배송 주간", 0, 1)
        val failed = Load.Failed("불러오지 못했습니다", IllegalStateException())
        val noPromotions = Load.Ready(Promotions())
        val noExhibitions = Load.Ready(emptyList<Exhibition>())
        val noRanking = Load.Ready(emptyList<RankedProduct>())
        val guest = Load.Ready<Recommendations?>(null)

        test("이메일은 골뱅이 앞뒤와 점 뒤에 글자가 있어야 한다") {
            EmailRules.isEmail("buyer@example.com") shouldBe true
            EmailRules.isEmail("  buyer@example.com  ") shouldBe true
            EmailRules.isEmail("") shouldBe false
            EmailRules.isEmail("buyer") shouldBe false
            EmailRules.isEmail("buyer@example") shouldBe false
            EmailRules.isEmail("@example.com") shouldBe false
            EmailRules.isEmail("buyer@example.") shouldBe false
            EmailRules.isEmail("buy er@example.com") shouldBe false
            EmailRules.isEmail("buyer@@example.com") shouldBe false
        }

        test("메인의 영역이 모두 비어야 빈 화면이다") {
            MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, noRanking, guest) shouldBe true
            MainDisplay.nothingToShow(
                noPromotions,
                noExhibitions,
                noRanking,
                noRanking,
                Load.Ready(Recommendations(RecommendationBasis.entries.first(), emptyList())),
            ) shouldBe true
        }

        test("영역 하나라도 보일 것이 있으면 빈 화면이 아니다") {
            val ranked = Load.Ready(listOf(RankedProduct(1, product)))
            MainDisplay.nothingToShow(Load.Ready(Promotions(strip = strip)), noExhibitions, noRanking, noRanking, guest) shouldBe false
            MainDisplay.nothingToShow(Load.Ready(Promotions(banners = listOf(strip))), noExhibitions, noRanking, noRanking, guest) shouldBe false
            MainDisplay.nothingToShow(
                noPromotions,
                Load.Ready(listOf(Exhibition("EX-1", "키보드 모음", "", 0, 1, listOf(product)))),
                noRanking,
                noRanking,
                guest,
            ) shouldBe false
            MainDisplay.nothingToShow(noPromotions, noExhibitions, ranked, noRanking, guest) shouldBe false
            MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, ranked, guest) shouldBe false
            MainDisplay.nothingToShow(
                noPromotions,
                noExhibitions,
                noRanking,
                noRanking,
                Load.Ready(Recommendations(RecommendationBasis.entries.first(), listOf(product))),
            ) shouldBe false
        }

        test("불러오는 중이거나 실패한 영역이 있으면 빈 화면으로 보지 않는다") {
            MainDisplay.nothingToShow(Load.Loading, noExhibitions, noRanking, noRanking, guest) shouldBe false
            MainDisplay.nothingToShow(failed, noExhibitions, noRanking, noRanking, guest) shouldBe false
            MainDisplay.nothingToShow(noPromotions, Load.Loading, noRanking, noRanking, guest) shouldBe false
            MainDisplay.nothingToShow(noPromotions, noExhibitions, failed, noRanking, guest) shouldBe false
            MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, Load.Loading, guest) shouldBe false
            MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, noRanking, Load.Loading) shouldBe false
            MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, noRanking, failed) shouldBe false
        }
    })
