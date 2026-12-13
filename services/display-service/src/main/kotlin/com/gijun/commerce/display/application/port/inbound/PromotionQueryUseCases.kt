package com.gijun.commerce.display.application.port.inbound

import com.gijun.commerce.display.application.dto.query.ListAdminPromotionsQuery
import com.gijun.commerce.display.application.dto.result.AdminPromotionPageResult
import com.gijun.commerce.display.application.dto.result.VisiblePromotionsResult

interface GetVisiblePromotionsUseCase {
    suspend fun getVisiblePromotions(): VisiblePromotionsResult
}

interface ListAdminPromotionsUseCase {
    suspend fun listAdminPromotions(query: ListAdminPromotionsQuery): AdminPromotionPageResult
}
