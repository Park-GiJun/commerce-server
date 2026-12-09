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
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScreenRuleTest {
    private val product = DisplayProduct("P-1", "기계식 키보드", 89_000)
    private val strip = Promotion("PR-1", "무료배송 주간", 0, 1)
    private val failed = Load.Failed("불러오지 못했습니다", IllegalStateException())
    private val noPromotions = Load.Ready(Promotions())
    private val noExhibitions = Load.Ready(emptyList<Exhibition>())
    private val noRanking = Load.Ready(emptyList<RankedProduct>())
    private val guest = Load.Ready<Recommendations?>(null)

    @Test
    fun `이메일은 골뱅이 앞뒤와 점 뒤에 글자가 있어야 한다`() {
        assertTrue(EmailRules.isEmail("buyer@example.com"))
        assertTrue(EmailRules.isEmail("  buyer@example.com  "))
        assertFalse(EmailRules.isEmail(""))
        assertFalse(EmailRules.isEmail("buyer"))
        assertFalse(EmailRules.isEmail("buyer@example"))
        assertFalse(EmailRules.isEmail("@example.com"))
        assertFalse(EmailRules.isEmail("buyer@example."))
        assertFalse(EmailRules.isEmail("buy er@example.com"))
        assertFalse(EmailRules.isEmail("buyer@@example.com"))
    }

    @Test
    fun `메인의 영역이 모두 비어야 빈 화면이다`() {
        assertTrue(MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, noRanking, guest))
        assertTrue(
            MainDisplay.nothingToShow(
                noPromotions,
                noExhibitions,
                noRanking,
                noRanking,
                Load.Ready(Recommendations(RecommendationBasis.entries.first(), emptyList())),
            ),
        )
    }

    @Test
    fun `영역 하나라도 보일 것이 있으면 빈 화면이 아니다`() {
        val ranked = Load.Ready(listOf(RankedProduct(1, product)))
        assertFalse(MainDisplay.nothingToShow(Load.Ready(Promotions(strip = strip)), noExhibitions, noRanking, noRanking, guest))
        assertFalse(MainDisplay.nothingToShow(Load.Ready(Promotions(banners = listOf(strip))), noExhibitions, noRanking, noRanking, guest))
        assertFalse(
            MainDisplay.nothingToShow(
                noPromotions,
                Load.Ready(listOf(Exhibition("EX-1", "키보드 모음", "", 0, 1, listOf(product)))),
                noRanking,
                noRanking,
                guest,
            ),
        )
        assertFalse(MainDisplay.nothingToShow(noPromotions, noExhibitions, ranked, noRanking, guest))
        assertFalse(MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, ranked, guest))
        assertFalse(
            MainDisplay.nothingToShow(
                noPromotions,
                noExhibitions,
                noRanking,
                noRanking,
                Load.Ready(Recommendations(RecommendationBasis.entries.first(), listOf(product))),
            ),
        )
    }

    @Test
    fun `불러오는 중이거나 실패한 영역이 있으면 빈 화면으로 보지 않는다`() {
        assertFalse(MainDisplay.nothingToShow(Load.Loading, noExhibitions, noRanking, noRanking, guest))
        assertFalse(MainDisplay.nothingToShow(failed, noExhibitions, noRanking, noRanking, guest))
        assertFalse(MainDisplay.nothingToShow(noPromotions, Load.Loading, noRanking, noRanking, guest))
        assertFalse(MainDisplay.nothingToShow(noPromotions, noExhibitions, failed, noRanking, guest))
        assertFalse(MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, Load.Loading, guest))
        assertFalse(MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, noRanking, Load.Loading))
        assertFalse(MainDisplay.nothingToShow(noPromotions, noExhibitions, noRanking, noRanking, failed))
    }
}
