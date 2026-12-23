package com.gijun.commerce.display.application.port.inbound

import com.gijun.commerce.display.application.dto.query.ListAdminPromotionsQuery
import com.gijun.commerce.display.application.dto.result.AdminPromotionPageResult
import com.gijun.commerce.display.application.dto.result.VisiblePromotionsResult

interface GetVisiblePromotionsUseCase {
    fun getVisiblePromotions(): VisiblePromotionsResult
}

interface ListAdminPromotionsUseCase {
    fun listAdminPromotions(query: ListAdminPromotionsQuery): AdminPromotionPageResult
}
