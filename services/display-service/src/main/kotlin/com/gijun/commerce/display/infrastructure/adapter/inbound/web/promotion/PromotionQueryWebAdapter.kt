package com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion

import com.gijun.commerce.display.application.port.inbound.GetVisiblePromotionsUseCase
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion.dto.VisiblePromotionsResponse
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/display/promotions", version = "1")
class PromotionQueryWebAdapter(
    private val getVisiblePromotionsUseCase: GetVisiblePromotionsUseCase,
) {
    @GetMapping
    suspend fun getVisiblePromotions(): ApiResponse<VisiblePromotionsResponse> =
        ApiResponse.ok(VisiblePromotionsResponse.from(getVisiblePromotionsUseCase.getVisiblePromotions()))
}
