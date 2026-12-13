package com.gijun.commerce.client.core.nav

import com.gijun.commerce.client.contract.ApiQuery
import com.gijun.commerce.client.core.model.FaqCategory
import com.gijun.commerce.client.core.rule.SupportRules

data class FaqParams(
    val category: FaqCategory? = null,
    val q: String? = null,
) {
    fun toSearch(): String {
        val pairs =
            listOfNotNull(
                category?.let { CATEGORY to it.name },
                q?.let { ApiQuery.Q to it },
            )
        if (pairs.isEmpty()) return ""
        return pairs.joinToString("&", prefix = "?") { (name, value) -> name + "=" + PercentCodec.encode(value) }
    }

    fun toUrl(): String = Route.FAQ_URL + toSearch()

    companion object {
        const val CATEGORY = "category"

        fun of(
            category: FaqCategory?,
            q: String?,
        ): FaqParams = FaqParams(category, SupportRules.normalizeQuery(q))

        fun parse(search: String): FaqParams {
            val values = PercentCodec.query(search)
            return of(FaqCategory.of(values[CATEGORY]), values[ApiQuery.Q])
        }
    }
}
