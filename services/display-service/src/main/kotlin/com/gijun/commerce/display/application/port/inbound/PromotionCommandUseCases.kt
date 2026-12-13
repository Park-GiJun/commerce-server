package com.gijun.commerce.display.application.port.inbound

import com.gijun.commerce.display.application.dto.command.CreatePromotionCommand
import com.gijun.commerce.display.application.dto.command.EndPromotionCommand
import com.gijun.commerce.display.application.dto.command.PublishPromotionCommand
import com.gijun.commerce.display.application.dto.result.AdminPromotionResult

interface CreatePromotionUseCase {
    suspend fun createPromotion(command: CreatePromotionCommand): AdminPromotionResult
}

interface PublishPromotionUseCase {
    suspend fun publishPromotion(command: PublishPromotionCommand): AdminPromotionResult
}

interface EndPromotionUseCase {
    suspend fun endPromotion(command: EndPromotionCommand): AdminPromotionResult
}
