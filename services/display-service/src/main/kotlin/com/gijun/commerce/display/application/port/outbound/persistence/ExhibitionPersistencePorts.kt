package com.gijun.commerce.display.application.port.outbound.persistence

import com.gijun.commerce.display.application.dto.condition.AdminDisplayListCondition
import com.gijun.commerce.display.application.dto.condition.VisibleExhibitionCondition
import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.exhibition.model.ExhibitionModel
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId

interface ExhibitionQueryPersistencePort {
    fun findVisible(condition: VisibleExhibitionCondition): List<ExhibitionModel>

    fun findById(exhibitionId: ExhibitionId): ExhibitionModel?

    fun findAll(condition: AdminDisplayListCondition): List<ExhibitionModel>
}

interface ExhibitionCommandPersistencePort {
    fun nextExhibitionId(): ExhibitionId

    fun findByIdForUpdate(exhibitionId: ExhibitionId): ExhibitionModel?

    fun insert(exhibition: ExhibitionModel)

    fun updateStatus(
        exhibition: ExhibitionModel,
        from: DisplayStatus,
    ): Boolean
}
