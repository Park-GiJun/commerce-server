package com.gijun.commerce.display.application.dto.condition

import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import com.gijun.commerce.display.domain.promotion.enums.PromotionPlacement
import java.time.Instant

data class VisiblePromotionCondition(
    val placement: PromotionPlacement,
    val now: Instant,
    val limit: Int,
)

data class VisibleExhibitionCondition(
    val now: Instant,
    val limit: Int,
)

data class AdminDisplayListCondition(
    val status: DisplayStatus?,
    val cursor: AdminDisplayCursor?,
    val limit: Int,
)
