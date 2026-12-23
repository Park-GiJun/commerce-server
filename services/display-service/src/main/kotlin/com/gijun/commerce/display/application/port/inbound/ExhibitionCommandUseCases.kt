package com.gijun.commerce.display.application.port.inbound

import com.gijun.commerce.display.application.dto.command.CreateExhibitionCommand
import com.gijun.commerce.display.application.dto.command.EndExhibitionCommand
import com.gijun.commerce.display.application.dto.command.PublishExhibitionCommand
import com.gijun.commerce.display.application.dto.result.AdminExhibitionResult

interface CreateExhibitionUseCase {
    fun createExhibition(command: CreateExhibitionCommand): AdminExhibitionResult
}

interface PublishExhibitionUseCase {
    fun publishExhibition(command: PublishExhibitionCommand): AdminExhibitionResult
}

interface EndExhibitionUseCase {
    fun endExhibition(command: EndExhibitionCommand): AdminExhibitionResult
}
