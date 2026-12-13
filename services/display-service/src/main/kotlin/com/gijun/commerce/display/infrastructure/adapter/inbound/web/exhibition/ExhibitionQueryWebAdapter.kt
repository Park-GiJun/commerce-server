package com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition

import com.gijun.commerce.display.application.dto.query.GetExhibitionQuery
import com.gijun.commerce.display.application.port.inbound.GetExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.GetVisibleExhibitionsUseCase
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition.dto.ExhibitionListResponse
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition.dto.ExhibitionResponse
import com.gijun.commerce.display.shared.web.common.requestValue
import com.gijun.commerce.shared.web.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/display/exhibitions", version = "1")
class ExhibitionQueryWebAdapter(
    private val getVisibleExhibitionsUseCase: GetVisibleExhibitionsUseCase,
    private val getExhibitionUseCase: GetExhibitionUseCase,
) {
    @GetMapping
    suspend fun getVisibleExhibitions(): ApiResponse<ExhibitionListResponse> =
        ApiResponse.ok(ExhibitionListResponse.from(getVisibleExhibitionsUseCase.getVisibleExhibitions()))

    @GetMapping("/{exhibitionId}")
    suspend fun getExhibition(
        @PathVariable exhibitionId: String,
    ): ApiResponse<ExhibitionResponse> {
        val query = GetExhibitionQuery(requestValue("exhibitionId") { ExhibitionId(exhibitionId) })
        return ApiResponse.ok(ExhibitionResponse.from(getExhibitionUseCase.getExhibition(query)))
    }
}
