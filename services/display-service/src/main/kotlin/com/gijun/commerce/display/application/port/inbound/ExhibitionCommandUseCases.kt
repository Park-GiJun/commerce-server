package com.gijun.commerce.display.application.port.inbound

import com.gijun.commerce.display.application.dto.command.CreateExhibitionCommand
import com.gijun.commerce.display.application.dto.command.EndExhibitionCommand
import com.gijun.commerce.display.application.dto.command.PublishExhibitionCommand
import com.gijun.commerce.display.application.dto.result.AdminExhibitionResult

interface CreateExhibitionUseCase {
    suspend fun createExhibition(command: CreateExhibitionCommand): AdminExhibitionResult
}

interface PublishExhibitionUseCase {
    suspend fun publishExhibition(command: PublishExhibitionCommand): AdminExhibitionResult
}

interface EndExhibitionUseCase {
    suspend fun endExhibition(command: EndExhibitionCommand): AdminExhibitionResult
}
