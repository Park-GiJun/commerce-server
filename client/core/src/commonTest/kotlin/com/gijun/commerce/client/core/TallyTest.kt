package com.gijun.commerce.client.core

import com.gijun.commerce.client.core.rule.Tally
import com.gijun.commerce.client.core.rule.TallyPage
import com.gijun.commerce.client.core.text.OverviewText
import com.gijun.commerce.client.core.text.UiText
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val PAGE = 3

private class Pages(
    private val rows: List<Int>,
) {
    val asked = mutableListOf<String?>()

    fun load(cursor: String?): TallyPage<Int> {
        asked += cursor
        val from = cursor?.toInt() ?: 0
        val next = from + PAGE
        return TallyPage(rows.drop(from).take(PAGE), next.toString().takeIf { next < rows.size })
    }
}

private fun detail(
    tally: Tally<Int>,
    none: String = "없습니다",
): String = OverviewText.detail(tally, tally.found.map { "상품 $it" }, none, UiText.UNIT_ITEM)

class TallyTest :
    FunSpec({
        test("다음 페이지가 없으면 정확한 건수다") {
            val tally = Tally.of(1, page = Pages(listOf(1, 2, 3))::load)
            tally shouldBe Tally(listOf(1, 2, 3), 3, partial = false)
            OverviewText.count(tally, UiText.UNIT_CASE) shouldBe "3건"
        }

        test("다음 페이지가 남으면 이상이라고 적고 어디까지 셌는지 적는다") {
            val tally = Tally.of(1, page = Pages((1..7).toList())::load)
            tally.partial shouldBe true
            OverviewText.count(tally, UiText.UNIT_CASE) shouldBe "3건 이상"
            detail(tally) shouldBe "상품 1 외 2개. 앞에서부터 3개까지만 셌습니다"
        }

        test("정한 페이지까지만 커서로 이어 읽는다") {
            val pages = Pages((1..20).toList())
            val tally = Tally.of(2, matches = { it % 2 == 0 }, page = pages::load)
            pages.asked shouldBe listOf(null, "3")
            tally shouldBe Tally(listOf(2, 4, 6), 6, partial = true)
        }

        test("마지막 페이지에서 멈추면 정확한 건수다") {
            val pages = Pages((1..5).toList())
            Tally.of(4, matches = { it > 4 }, page = pages::load) shouldBe Tally(listOf(5), 5, partial = false)
            pages.asked.size shouldBe 2
        }

        test("센 데까지 하나도 없으면 없다고 단정하지 않는다") {
            val tally = Tally.of(1, matches = { false }, page = Pages((1..7).toList())::load)
            OverviewText.count(tally, UiText.UNIT_ITEM) shouldBe "0개"
            detail(tally) shouldBe "앞에서부터 3개까지만 셌습니다"
        }

        test("끝까지 세고 하나도 없으면 없다고 적는다") {
            detail(Tally.of(1, page = Pages(emptyList())::load)) shouldBe "없습니다"
        }

        test("하나면 이름만 적는다") {
            detail(Tally.of(1, page = Pages(listOf(4))::load)) shouldBe "상품 4"
        }
    })
