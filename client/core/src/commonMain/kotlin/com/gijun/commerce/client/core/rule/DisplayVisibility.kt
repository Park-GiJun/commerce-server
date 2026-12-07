package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.DisplayStatus

object DisplayVisibility {
    fun isVisible(
        status: DisplayStatus,
        startsAtMillis: Long,
        endsAtMillis: Long,
        nowMillis: Long,
    ): Boolean = status == DisplayStatus.PUBLISHED && startsAtMillis <= nowMillis && nowMillis < endsAtMillis

    fun isPeriodEnded(
        endsAtMillis: Long,
        nowMillis: Long,
    ): Boolean = endsAtMillis <= nowMillis

    fun canPublish(status: DisplayStatus): Boolean = status == DisplayStatus.DRAFT

    fun canEnd(status: DisplayStatus): Boolean = status != DisplayStatus.ENDED

    fun <T> ordered(
        rows: List<T>,
        displayOrder: (T) -> Int,
        startsAtMillis: (T) -> Long,
        id: (T) -> String,
    ): List<T> = rows.sortedWith(compareBy<T> { displayOrder(it) }.thenByDescending { startsAtMillis(it) }.thenBy { id(it) })
}
