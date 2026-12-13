package com.gijun.commerce.display.domain.display.service

import com.gijun.commerce.display.domain.display.enums.DisplayStatus
import com.gijun.commerce.display.domain.display.vo.DisplayPeriod
import java.time.Instant

object DisplayVisibility {
    const val STRIP_LIMIT = 1
    const val BANNER_LIMIT = 5
    const val EXHIBITION_LIMIT = 5
    const val EXHIBITION_PREVIEW_PRODUCTS = 4

    fun isVisible(
        status: DisplayStatus,
        period: DisplayPeriod,
        now: Instant,
    ): Boolean = status == DisplayStatus.PUBLISHED && period.contains(now)
}
