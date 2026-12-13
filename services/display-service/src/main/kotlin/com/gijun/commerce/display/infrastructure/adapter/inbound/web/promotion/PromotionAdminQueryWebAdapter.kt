package com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion

import com.gijun.commerce.display.application.port.inbound.ListAdminPromotionsUseCase
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion.dto.AdminPromotionListRequest
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.promotion.dto.AdminPromotionPageResponse
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/display/promotions", version = "1")
class PromotionAdminQueryWebAdapter(
    private val listAdminPromotionsUseCase: ListAdminPromotionsUseCase,
) {
    @GetMapping
    suspend fun listAdminPromotions(
        @RequestParam(required = false) status: String?,
        @RequestParam(required = false) size: String?,
        @RequestParam(required = false) cursor: String?,
    ): ApiResponse<AdminPromotionPageResponse> {
        val query = AdminPromotionListRequest(status, size, cursor).toQuery()
        return ApiResponse.ok(AdminPromotionPageResponse.from(listAdminPromotionsUseCase.listAdminPromotions(query)))
    }
}
