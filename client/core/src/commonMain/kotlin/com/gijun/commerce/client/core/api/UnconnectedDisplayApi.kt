package com.gijun.commerce.client.core.api

import com.gijun.commerce.client.core.gateway.GatewayCommerceApi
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
import com.gijun.commerce.client.core.text.GatewayText

object UnconnectedDisplayApi : DisplayApi {
    private fun unconnected(): Nothing = throw ApiException(GatewayCommerceApi.NOT_CONNECTED, GatewayText.NOT_CONNECTED)

    override suspend fun promotions(): Promotions = unconnected()

    override suspend fun exhibitions(): List<Exhibition> = unconnected()

    override suspend fun exhibition(exhibitionId: String): Exhibition = unconnected()

    override suspend fun popularRanking(size: Int): List<RankedProduct> = unconnected()

    override suspend fun realtimeRanking(size: Int): List<RankedProduct> = unconnected()

    override suspend fun recommendations(size: Int): Recommendations = unconnected()

    override suspend fun createPromotion(request: NewPromotion): AdminPromotion = unconnected()

    override suspend fun publishPromotion(promotionId: String): AdminPromotion = unconnected()

    override suspend fun endPromotion(promotionId: String): AdminPromotion = unconnected()

    override suspend fun adminPromotions(query: AdminDisplayQuery): AdminPromotionPage = unconnected()

    override suspend fun createExhibition(request: NewExhibition): AdminExhibition = unconnected()

    override suspend fun publishExhibition(exhibitionId: String): AdminExhibition = unconnected()

    override suspend fun endExhibition(exhibitionId: String): AdminExhibition = unconnected()

    override suspend fun adminExhibitions(query: AdminDisplayQuery): AdminExhibitionPage = unconnected()

    override suspend fun adminExhibition(exhibitionId: String): AdminExhibition = unconnected()
}
