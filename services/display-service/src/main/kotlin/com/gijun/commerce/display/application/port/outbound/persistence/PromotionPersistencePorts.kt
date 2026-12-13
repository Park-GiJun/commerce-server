package com.gijun.commerce.display.application.port.outbound.persistence

import com.gijun.commerce.display.application.dto.condition.AdminDisplayListCondition
import com.gijun.commerce.display.application.dto.condition.VisiblePromotionCondition
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.promotion.model.PromotionModel
import com.gijun.commerce.display.domain.promotion.vo.PromotionId

interface PromotionQueryPersistencePort {
    suspend fun findVisible(condition: VisiblePromotionCondition): List<PromotionModel>

    suspend fun findAll(condition: AdminDisplayListCondition): List<PromotionModel>
}

interface PromotionCommandPersistencePort {
    suspend fun nextPromotionId(): PromotionId

    suspend fun findByIdForUpdate(promotionId: PromotionId): PromotionModel?

    suspend fun insert(promotion: PromotionModel)

    suspend fun updateStatus(
        promotion: PromotionModel,
        from: DisplayStatus,
    ): Boolean
}
