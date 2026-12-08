package com.gijun.commerce.client.contract

enum class PromotionPlacement {
    STRIP,
    BANNER,
    ;

    companion object {
        fun of(wire: String?): PromotionPlacement? = entries.firstOrNull { it.name == wire }
    }
}

enum class DisplayStatus {
    DRAFT,
    PUBLISHED,
    ENDED,
    ;

    companion object {
        fun of(wire: String?): DisplayStatus? = entries.firstOrNull { it.name == wire }
    }
}

enum class RecommendationBasis {
    PURCHASED_CATEGORY,
    POPULAR,
    ;

    companion object {
        fun of(wire: String?): RecommendationBasis? = entries.firstOrNull { it.name == wire }
    }
}

enum class BucketGranularity {
    MINUTE,
    HOUR,
    ;

    companion object {
        fun of(wire: String?): BucketGranularity? = entries.firstOrNull { it.name == wire }
    }
}
