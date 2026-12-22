package com.gijun.commerce.client.core.format

import com.gijun.commerce.client.core.text.ShopText

object Format {
    private const val GROUP = 3
    private const val MILLIS_PER_SECOND = 1_000L
    private const val SECONDS_PER_MINUTE = 60L
    private const val CLOCK_DIGITS = 2

    fun number(value: Long): String {
        val digits = if (value < 0) value.toString().drop(1) else value.toString()
        val grouped = digits.reversed().chunked(GROUP).joinToString(",").reversed()
        return if (value < 0) "-$grouped" else grouped
    }

    fun won(value: Long): String = number(value) + ShopText.WON

    fun countdown(millis: Long): String {
        val seconds = (maxOf(millis, 0L) + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
        val minutes = seconds / SECONDS_PER_MINUTE
        val rest = seconds % SECONDS_PER_MINUTE
        return minutes.toString().padStart(CLOCK_DIGITS, '0') + ":" + rest.toString().padStart(CLOCK_DIGITS, '0')
    }
}
