package com.gijun.commerce.client.core.rule

object SettlingWait {
    const val SLOW_AFTER_MILLIS = 10_000L
    const val POLL_MILLIS = 800L
    const val SLOW_POLL_MILLIS = 5_000L

    fun isSlow(waitedMillis: Long): Boolean = waitedMillis >= SLOW_AFTER_MILLIS

    fun pollMillis(waitedMillis: Long): Long = if (isSlow(waitedMillis)) SLOW_POLL_MILLIS else POLL_MILLIS
}
