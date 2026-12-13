package com.gijun.commerce.display.application.dto.command

import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionDescription
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionId
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionProducts
import com.gijun.commerce.display.domain.exhibition.vo.ExhibitionTitle

data class CreateExhibitionCommand(
    val title: ExhibitionTitle,
    val description: ExhibitionDescription,
    val period: DisplayPeriod,
    val displayOrder: DisplayOrder,
    val products: ExhibitionProducts,
    val actorId: UserId,
)

data class PublishExhibitionCommand(
    val exhibitionId: ExhibitionId,
    val actorId: UserId,
)

data class EndExhibitionCommand(
    val exhibitionId: ExhibitionId,
    val actorId: UserId,
)
