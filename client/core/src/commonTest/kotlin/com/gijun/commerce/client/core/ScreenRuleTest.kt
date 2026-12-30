package com.gijun.commerce.client.core

import com.gijun.commerce.client.contract.RecommendationBasis
import com.gijun.commerce.client.core.model.DisplayProduct
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.Promotion
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.model.Recommendations
import com.gijun.commerce.client.core.rule.EmailRules
import com.gijun.commerce.client.core.rule.PasswordProblem
import com.gijun.commerce.client.core.rule.PasswordRules
import com.gijun.commerce.client.core.text.AuthText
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

        test("이메일은 골뱅이가 하나이고 앞뒤에 글자가 있으며 공백이 없어야 한다") {
            EmailRules.isEmail("buyer@example.com") shouldBe true
            EmailRules.isEmail("  buyer@example.com  ") shouldBe true
            EmailRules.isEmail("") shouldBe false
            EmailRules.isEmail("buyer") shouldBe false
            EmailRules.isEmail("buyer@example") shouldBe true
            EmailRules.isEmail("Buyer@Example.COM") shouldBe true
            EmailRules.isEmail("@example.com") shouldBe false
            EmailRules.isEmail("buyer@") shouldBe false
            EmailRules.isEmail("buy er@example.com") shouldBe false
            EmailRules.isEmail("buyer@@example.com") shouldBe false
            EmailRules.isEmail("a".repeat(252) + "@b") shouldBe true
            EmailRules.isEmail("a".repeat(253) + "@b") shouldBe false
        }

        test("비밀번호는 8자 이상이고 UTF-8 로 72바이트 이하여야 한다") {
            PasswordRules.problem("1234567") shouldBe PasswordProblem.TOO_SHORT
            PasswordRules.problem("") shouldBe PasswordProblem.TOO_SHORT
            PasswordRules.problem("12345678") shouldBe null
            PasswordRules.problem("a".repeat(72)) shouldBe null
            PasswordRules.problem("a".repeat(73)) shouldBe PasswordProblem.TOO_LONG
            PasswordRules.problem("가".repeat(24)) shouldBe null
            PasswordRules.problem("가".repeat(25)) shouldBe PasswordProblem.TOO_LONG
        }

        test("비밀번호의 앞뒤 공백은 지우지 않고 센다") {
            PasswordRules.problem(" 123456 ") shouldBe null
        }

        test("비밀번호의 안내에는 규칙의 숫자가 들어간다") {
            AuthText.passwordProblem(PasswordProblem.TOO_SHORT).contains("8자") shouldBe true
            AuthText.passwordProblem(PasswordProblem.TOO_LONG).contains("72자") shouldBe true
            AuthText.passwordProblem(PasswordProblem.TOO_LONG).contains("24자") shouldBe true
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
