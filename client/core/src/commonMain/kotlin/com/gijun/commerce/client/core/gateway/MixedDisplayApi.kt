package com.gijun.commerce.client.core.gateway

import com.gijun.commerce.client.core.api.DisplayApi
import com.gijun.commerce.client.core.api.UnconnectedDisplayApi
import com.gijun.commerce.client.core.model.Exhibition
import com.gijun.commerce.client.core.model.Promotions
import com.gijun.commerce.client.core.model.RankedProduct
import com.gijun.commerce.client.core.model.Recommendations

class MixedDisplayApi(
    private val contents: DisplayApi,
    private val rankings: DisplayApi,
) : DisplayApi by UnconnectedDisplayApi {
    override suspend fun promotions(): Promotions = contents.promotions()

    override suspend fun exhibitions(): List<Exhibition> = contents.exhibitions()

    override suspend fun exhibition(exhibitionId: String): Exhibition = contents.exhibition(exhibitionId)

    override suspend fun popularRanking(size: Int): List<RankedProduct> = rankings.popularRanking(size)

    override suspend fun realtimeRanking(size: Int): List<RankedProduct> = rankings.realtimeRanking(size)

    override suspend fun recommendations(size: Int): Recommendations = rankings.recommendations(size)
}
