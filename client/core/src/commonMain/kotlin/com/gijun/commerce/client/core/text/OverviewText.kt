package com.gijun.commerce.client.core.text

import com.gijun.commerce.client.core.format.Format
import com.gijun.commerce.client.core.rule.Tally

object OverviewText {
    const val TITLE = "현황"
    const val SUB = "지금 처리할 일과 노출 중인 전시를 봅니다."
    const val READY_SHIPMENTS = "출고를 기다리는 배송"
    const val DRAFT_PRODUCTS = "공개 전 상품"
    const val SOLD_OUT_PRODUCTS = "재고가 없는 상품"
    const val VISIBLE_PROMOTIONS = "노출 중인 이벤트"
    const val VISIBLE_EXHIBITIONS = "노출 중인 기획전"
    const val NOTHING_TO_SHIP = "지금 출고할 배송이 없습니다"
    const val NO_DRAFTS = "등록한 상품이 모두 공개되어 있습니다"
    const val ALL_IN_STOCK = "공개한 상품에 모두 가용 재고가 있습니다"
    const val NO_VISIBLE_PROMOTION = "메인 화면에 나오는 이벤트가 없습니다"
    const val NO_VISIBLE_EXHIBITION = "메인 화면에 나오는 기획전이 없습니다"

    fun loading(title: String): String = "$title 세는 중"

    fun count(
        tally: Tally<*>,
        unit: String,
    ): String = Format.number(tally.count.toLong()) + unit + if (tally.partial && tally.count > 0) " 이상" else ""

    fun detail(
        tally: Tally<*>,
        names: List<String>,
        none: String,
        unit: String,
    ): String {
        val first = names.firstOrNull()
        val summary =
            when {
                first == null && tally.partial -> null
                first == null -> none
                names.size == 1 -> first
                else -> "$first 외 ${Format.number(names.size - 1L)}$unit"
            }
        val range = if (tally.partial) "앞에서부터 ${Format.number(tally.seen.toLong())}${unit}까지만 셌습니다" else null
        return listOfNotNull(summary, range).joinToString(". ")
    }
}
