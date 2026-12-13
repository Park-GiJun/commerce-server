package com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition

import com.gijun.commerce.display.application.dto.command.EndExhibitionCommand
import com.gijun.commerce.display.application.dto.command.PublishExhibitionCommand
import com.gijun.commerce.display.application.port.inbound.CreateExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.EndExhibitionUseCase
import com.gijun.commerce.display.application.port.inbound.PublishExhibitionUseCase
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition.dto.AdminExhibitionResponse
import com.gijun.commerce.display.infrastructure.adapter.inbound.web.exhibition.dto.CreateExhibitionRequest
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
@RequestMapping("/api/admin/display/exhibitions", version = "1")
class ExhibitionAdminCommandWebAdapter(
    private val createExhibitionUseCase: CreateExhibitionUseCase,
    private val publishExhibitionUseCase: PublishExhibitionUseCase,
    private val endExhibitionUseCase: EndExhibitionUseCase,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    suspend fun createExhibition(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @RequestBody request: CreateExhibitionRequest,
    ): ApiResponse<AdminExhibitionResponse> =
        ApiResponse.ok(AdminExhibitionResponse.from(createExhibitionUseCase.createExhibition(request.toCommand(actorId(userId)))))

    @PostMapping("/{exhibitionId}/publish")
    suspend fun publishExhibition(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @PathVariable exhibitionId: String,
    ): ApiResponse<AdminExhibitionResponse> {
        val command = PublishExhibitionCommand(requestValue("exhibitionId") { ExhibitionId(exhibitionId) }, actorId(userId))
        return ApiResponse.ok(AdminExhibitionResponse.from(publishExhibitionUseCase.publishExhibition(command)))
    }

    @PostMapping("/{exhibitionId}/end")
    suspend fun endExhibition(
        @RequestHeader(USER_ID_HEADER) userId: String,
        @PathVariable exhibitionId: String,
    ): ApiResponse<AdminExhibitionResponse> {
        val command = EndExhibitionCommand(requestValue("exhibitionId") { ExhibitionId(exhibitionId) }, actorId(userId))
        return ApiResponse.ok(AdminExhibitionResponse.from(endExhibitionUseCase.endExhibition(command)))
    }
}
