package com.gijun.commerce.client.contract

object DisplayApiPaths {
    const val PROMOTIONS = "/api/display/promotions"
    const val EXHIBITIONS = "/api/display/exhibitions"
    const val POPULAR_RANKING = "/api/display/rankings/popular"
    const val REALTIME_RANKING = "/api/display/rankings/realtime"
    const val MY_RECOMMENDATIONS = "/api/display/recommendations/me"

    fun exhibition(exhibitionId: String): String = "$EXHIBITIONS/$exhibitionId"
}

object AdminDisplayApiPaths {
    const val PROMOTIONS = "/api/admin/display/promotions"
    const val EXHIBITIONS = "/api/admin/display/exhibitions"

    fun publishPromotion(promotionId: String): String = "$PROMOTIONS/$promotionId/publish"

    fun endPromotion(promotionId: String): String = "$PROMOTIONS/$promotionId/end"

    fun exhibition(exhibitionId: String): String = "$EXHIBITIONS/$exhibitionId"

    fun publishExhibition(exhibitionId: String): String = exhibition(exhibitionId) + "/publish"

    fun endExhibition(exhibitionId: String): String = exhibition(exhibitionId) + "/end"
}
