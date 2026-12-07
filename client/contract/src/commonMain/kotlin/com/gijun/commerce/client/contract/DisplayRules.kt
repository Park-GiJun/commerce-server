package com.gijun.commerce.client.contract

object DisplayRules {
    const val TITLE_MAX_LENGTH = 60
    const val DESCRIPTION_MAX_LENGTH = 500
    const val LINK_URL_MAX_LENGTH = CommerceRules.IMAGE_URL_MAX_LENGTH
    const val DISPLAY_ORDER_MIN = 0
    const val DISPLAY_ORDER_MAX = 999
    const val DISPLAY_ORDER_DEFAULT = 0
    const val EXHIBITION_PRODUCTS_MIN = 1
    const val EXHIBITION_PRODUCTS_MAX = 20
    const val EXHIBITION_PREVIEW_PRODUCTS = 4
    const val VISIBLE_STRIP_LIMIT = 1
    const val VISIBLE_BANNER_LIMIT = 5
    const val VISIBLE_EXHIBITION_LIMIT = 5
    const val REALTIME_WINDOW_MINUTES = 60
    const val POPULAR_WINDOW_HOURS = 168
    const val MINUTE_BUCKET_RETENTION_HOURS = 2
    const val HOUR_BUCKET_RETENTION_DAYS = 8
    const val RECOMMENDATION_CATEGORY_LIMIT = 5
    const val RANKING_SIZE_MIN = CommerceRules.PAGE_SIZE_MIN
    const val RANKING_SIZE_MAX = CommerceRules.PAGE_SIZE_MAX
    const val RANKING_SIZE_DEFAULT = CommerceRules.PAGE_SIZE_DEFAULT

    private val UUID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    fun isPromotionId(value: String): Boolean = UUID.matches(value)

    fun isExhibitionId(value: String): Boolean = UUID.matches(value)

    fun isTitle(trimmed: String): Boolean = trimmed.length in 1..TITLE_MAX_LENGTH

    fun isDescription(trimmed: String): Boolean = trimmed.length <= DESCRIPTION_MAX_LENGTH

    fun isLinkUrl(value: String): Boolean = CommerceRules.isImageUrl(value)

    fun isDisplayOrder(value: Int): Boolean = value in DISPLAY_ORDER_MIN..DISPLAY_ORDER_MAX

    fun isPeriod(
        startsAtMillis: Long,
        endsAtMillis: Long,
    ): Boolean = startsAtMillis < endsAtMillis

    fun isExhibitionProducts(productIds: List<String>): Boolean =
        productIds.size in EXHIBITION_PRODUCTS_MIN..EXHIBITION_PRODUCTS_MAX &&
            productIds.toSet().size == productIds.size &&
            productIds.all { CommerceRules.isProductId(it) }

    fun isRankingSize(size: Int): Boolean = size in RANKING_SIZE_MIN..RANKING_SIZE_MAX
}
