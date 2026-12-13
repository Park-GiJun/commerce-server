package com.gijun.commerce.display.domain.display.vo

import java.time.Instant

data class DisplayPeriod(
    val startsAt: Instant,
    val endsAt: Instant,
) {
    init {
        require(startsAt.isBefore(endsAt)) { "시작 시각은 끝 시각보다 앞이다: $startsAt ~ $endsAt" }
    }

    fun contains(now: Instant): Boolean = !now.isBefore(startsAt) && now.isBefore(endsAt)

    fun isOver(now: Instant): Boolean = !now.isBefore(endsAt)
}
