package com.gijun.commerce.display.shared.infrastructure.config

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("commerce.display")
data class DisplayProperties(
    val copyBackfillPageSize: Int,
    val copyBackfillRetryInterval: Duration,
) {
    init {
        require(copyBackfillPageSize in 1..MAX_PAGE_SIZE) {
            "commerce.display.copy-backfill-page-size 는 1 이상 $MAX_PAGE_SIZE 이하여야 한다: $copyBackfillPageSize"
        }
        require(!copyBackfillRetryInterval.isNegative && !copyBackfillRetryInterval.isZero) {
            "commerce.display.copy-backfill-retry-interval 은 0보다 커야 한다: $copyBackfillRetryInterval"
        }
    }

    private companion object {
        const val MAX_PAGE_SIZE = 50
    }
}
