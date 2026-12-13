package com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition

import com.gijun.commerce.display.application.dto.query.GetAdminExhibitionQuery
import com.gijun.commerce.display.application.port.inbound.GetAdminExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.ListAdminExhibitionsUseCase
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition.dto.AdminExhibitionListRequest
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition.dto.AdminExhibitionPageResponse
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition.dto.AdminExhibitionResponse
import com.gijun.commerce.display.shared.web.common.requestValue
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/display/exhibitions", version = "1")
class ExhibitionAdminQueryWebAdapter(
    private val listAdminExhibitionsUseCase: ListAdminExhibitionsUseCase,
    private val getAdminExhibitionUseCase: GetAdminExhibitionUseCase,
) {
    @GetMapping
    suspend fun listAdminExhibitions(
        @RequestParam(required = false) status: String?,
        @RequestParam(required = false) size: String?,
        @RequestParam(required = false) cursor: String?,
    ): ApiResponse<AdminExhibitionPageResponse> {
        val query = AdminExhibitionListRequest(status, size, cursor).toQuery()
        return ApiResponse.ok(AdminExhibitionPageResponse.from(listAdminExhibitionsUseCase.listAdminExhibitions(query)))
    }

    @GetMapping("/{exhibitionId}")
    suspend fun getAdminExhibition(
        @PathVariable exhibitionId: String,
    ): ApiResponse<AdminExhibitionResponse> {
        val query = GetAdminExhibitionQuery(requestValue("exhibitionId") { ExhibitionId(exhibitionId) })
        return ApiResponse.ok(AdminExhibitionResponse.from(getAdminExhibitionUseCase.getAdminExhibition(query)))
    }
}
