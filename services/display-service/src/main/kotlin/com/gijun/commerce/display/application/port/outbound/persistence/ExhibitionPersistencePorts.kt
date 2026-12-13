package com.gijun.commerce.display.application.port.outbound.persistence

import com.gijun.commerce.display.application.dto.condition.AdminDisplayListCondition
import com.gijun.commerce.display.application.dto.condition.VisibleExhibitionCondition
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.exhibition.model.ExhibitionModel
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId

interface ExhibitionQueryPersistencePort {
    suspend fun findVisible(condition: VisibleExhibitionCondition): List<ExhibitionModel>

    suspend fun findById(exhibitionId: ExhibitionId): ExhibitionModel?

    suspend fun findAll(condition: AdminDisplayListCondition): List<ExhibitionModel>
}

interface ExhibitionCommandPersistencePort {
    suspend fun nextExhibitionId(): ExhibitionId

    suspend fun findByIdForUpdate(exhibitionId: ExhibitionId): ExhibitionModel?

    suspend fun insert(exhibition: ExhibitionModel)

    suspend fun updateStatus(
        exhibition: ExhibitionModel,
        from: DisplayStatus,
    ): Boolean
}
