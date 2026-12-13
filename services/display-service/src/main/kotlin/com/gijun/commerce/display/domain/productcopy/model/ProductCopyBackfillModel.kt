package com.gijun.commerce.display.domain.productcopy.model

import java.time.Instant

data class ProductCopyBackfillModel(
    val nextCursor: String?,
    val startedAt: Instant,
    val completedAt: Instant?,
) {
    init {
        require(nextCursor == null || nextCursor.isNotEmpty()) { "채우기 커서는 빈 문자열일 수 없다" }
        require(completedAt == null || !completedAt.isBefore(startedAt)) { "끝난 시각은 시작 시각보다 이르지 않다" }
    }

    val isCompleted: Boolean get() = completedAt != null
}
