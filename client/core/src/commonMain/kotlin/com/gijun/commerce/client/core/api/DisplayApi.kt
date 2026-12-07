package com.gijun.commerce.client.core.api

import com.gijun.commerce.client.contract.DisplayRules
import com.gijun.commerce.client.core.model.AdminDisplayQuery
import com.gijun.commerce.client.core.model.AdminExhibition
import com.gijun.commerce.client.core.model.AdminExhibitionPage
import com.gijun.commerce.client.core.model.AdminPromotion
import com.gijun.commerce.client.core.model.AdminPromotionPage
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.NewExhibition
import com.gijun.commerce.client.core.model.NewPromotion
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.model.Recommendations

interface DisplayApi {
    suspend fun promotions(): Promotions

    suspend fun exhibitions(): List<Exhibition>

    suspend fun exhibition(exhibitionId: String): Exhibition

    suspend fun popularRanking(size: Int = DisplayRules.RANKING_SIZE_DEFAULT): List<RankedProduct>

    suspend fun realtimeRanking(size: Int = DisplayRules.RANKING_SIZE_DEFAULT): List<RankedProduct>

    suspend fun recommendations(size: Int = DisplayRules.RANKING_SIZE_DEFAULT): Recommendations

    suspend fun createPromotion(request: NewPromotion): AdminPromotion

    suspend fun publishPromotion(promotionId: String): AdminPromotion

    suspend fun endPromotion(promotionId: String): AdminPromotion

    suspend fun adminPromotions(query: AdminDisplayQuery = AdminDisplayQuery()): AdminPromotionPage

    suspend fun createExhibition(request: NewExhibition): AdminExhibition

    suspend fun publishExhibition(exhibitionId: String): AdminExhibition

    suspend fun endExhibition(exhibitionId: String): AdminExhibition

    suspend fun adminExhibitions(query: AdminDisplayQuery = AdminDisplayQuery()): AdminExhibitionPage

    suspend fun adminExhibition(exhibitionId: String): AdminExhibition
}
