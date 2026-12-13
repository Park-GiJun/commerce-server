package com.gijun.commerce.display.application.port.inbound

import com.gijun.commerce.display.application.dto.command.ApplyProductPublishedCommand
import com.gijun.commerce.display.application.dto.command.BackfillProductCopiesCommand
import com.gijun.commerce.display.application.dto.result.BackfillProductCopiesResult

interface ApplyProductPublishedUseCase {
    suspend fun applyProductPublished(command: ApplyProductPublishedCommand)
}

interface BackfillProductCopiesUseCase {
    suspend fun backfillNextPage(command: BackfillProductCopiesCommand): BackfillProductCopiesResult
}
