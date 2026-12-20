package com.gijun.commerce.client.core.rule

import com.gijun.commerce.client.contract.CommerceRules
import com.gijun.commerce.client.core.model.ExactMath

object PaymentWindow {
    private const val MILLIS_PER_MINUTE = 60_000L
    const val WINDOW_MILLIS = CommerceRules.PAYMENT_WINDOW_MINUTES * MILLIS_PER_MINUTE
    const val GRACE_MILLIS = CommerceRules.EXPIRY_GRACE_MINUTES * MILLIS_PER_MINUTE
    const val URGENT_MILLIS = 5 * MILLIS_PER_MINUTE

    fun deadline(reservedAtMillis: Long): Long = ExactMath.add(reservedAtMillis, WINDOW_MILLIS)

    fun isOpen(
        nowMillis: Long,
        deadlineMillis: Long,
    ): Boolean = nowMillis <= deadlineMillis

    fun expiresAt(deadlineMillis: Long): Long = ExactMath.add(deadlineMillis, GRACE_MILLIS)

    fun isExpired(
        nowMillis: Long,
        deadlineMillis: Long,
    ): Boolean = nowMillis > expiresAt(deadlineMillis)

    fun remainingMillis(
        nowMillis: Long,
        deadlineMillis: Long,
    ): Long = if (isOpen(nowMillis, deadlineMillis)) deadlineMillis - nowMillis else 0L

    fun remainingMinutes(
        nowMillis: Long,
        deadlineMillis: Long,
    ): Long = (remainingMillis(nowMillis, deadlineMillis) + MILLIS_PER_MINUTE - 1) / MILLIS_PER_MINUTE

    fun isUrgent(
        nowMillis: Long,
        deadlineMillis: Long,
    ): Boolean = isOpen(nowMillis, deadlineMillis) && remainingMillis(nowMillis, deadlineMillis) <= URGENT_MILLIS
}
