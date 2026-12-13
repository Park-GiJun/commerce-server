package com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion

import com.gijun.commerce.display.application.dto.command.EndPromotionCommand
import com.gijun.commerce.display.application.dto.command.PublishPromotionCommand
import com.gijun.commerce.display.application.port.inbound.CreatePromotionUseCase
import com.gijun.commerce.display.application.port.inbound.EndPromotionUseCase
import com.gijun.commerce.display.application.port.inbound.PublishPromotionUseCase
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion.dto.AdminPromotionResponse
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion.dto.CreatePromotionRequest
import com.gijun.commerce.display.shared.web.common.USER_ID_HEADER
import com.gijun.commerce.display.shared.web.common.actorId
import com.gijun.commerce.display.shared.web.common.requestValue
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/display/promotions", version = "1")
class PromotionAdminCommandWebAdapter(
    private val createPromotionUseCase: CreatePromotionUseCase,
    private val publishPromotionUseCase: PublishPromotionUseCase,
    private val endPromotionUseCase: EndPromotionUseCase,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    suspend fun createPromotion(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @RequestBody request: CreatePromotionRequest,
    ): ApiResponse<AdminPromotionResponse> =
        ApiResponse.ok(AdminPromotionResponse.from(createPromotionUseCase.createPromotion(request.toCommand(actorId(userId)))))

    @PostMapping("/{promotionId}/publish")
    suspend fun publishPromotion(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @PathVariable promotionId: String,
    ): ApiResponse<AdminPromotionResponse> {
        val command = PublishPromotionCommand(requestValue("promotionId") { PromotionId(promotionId) }, actorId(userId))
        return ApiResponse.ok(AdminPromotionResponse.from(publishPromotionUseCase.publishPromotion(command)))
    }

    @PostMapping("/{promotionId}/end")
    suspend fun endPromotion(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @PathVariable promotionId: String,
    ): ApiResponse<AdminPromotionResponse> {
        val command = EndPromotionCommand(requestValue("promotionId") { PromotionId(promotionId) }, actorId(userId))
        return ApiResponse.ok(AdminPromotionResponse.from(endPromotionUseCase.endPromotion(command)))
    }
}
