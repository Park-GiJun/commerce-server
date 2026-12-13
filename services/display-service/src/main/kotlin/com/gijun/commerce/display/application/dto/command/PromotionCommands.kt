package com.gijun.commerce.display.application.dto.command

import com.gijun.commerce.contracts.vo.ImageUrl
import com.gijun.commerce.contracts.vo.UserId
import com.gijun.commerce.display.domain.display.vo.DisplayOrder
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import com.gijun.commerce.display.domain.display.vo.LinkUrl
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import com.gijun.commerce.display.domain.promotion.vo.PromotionId
import com.gijun.commerce.display.domain.promotion.vo.PromotionTitle

data class CreatePromotionCommand(
    val placement: PromotionPlacement,
    val title: PromotionTitle,
    val imageUrl: ImageUrl?,
    val linkUrl: LinkUrl?,
    val period: DisplayPeriod,
    val displayOrder: DisplayOrder,
    val actorId: UserId,
) {
    init {
        require(placement != PromotionPlacement.BANNER || imageUrl != null) { "배너는 이미지 주소가 있어야 한다" }
    }
}

data class PublishPromotionCommand(
    val promotionId: PromotionId,
    val actorId: UserId,
)

data class EndPromotionCommand(
    val promotionId: PromotionId,
    val actorId: UserId,
)
