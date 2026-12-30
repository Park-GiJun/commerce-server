package com.gijun.commerce.client.core.nav

enum class RankingKind {
    POPULAR,
    REALTIME,
    ;

    companion object {
        val DEFAULT = POPULAR

        fun of(name: String?): RankingKind? = entries.firstOrNull { it.name == name }
    }
}

data class RankingParams(
    val kind: RankingKind = RankingKind.DEFAULT,
) {
    fun toUrl(): String =
        if (kind == RankingKind.DEFAULT) Route.RANKINGS_URL else Route.RANKINGS_URL + "?" + KIND + "=" + PercentCodec.encode(kind.name)

    companion object {
        const val KIND = "kind"

        fun parse(search: String): RankingParams =
            RankingParams(RankingKind.of(PercentCodec.query(search)[KIND]) ?: RankingKind.DEFAULT)
    }
}
