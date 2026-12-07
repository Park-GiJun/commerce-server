package com.gijun.commerce.client.core.format

object Format {
    private const val GROUP = 3

    fun number(value: Long): String {
        val digits = if (value < 0) value.toString().drop(1) else value.toString()
        val grouped = digits.reversed().chunked(GROUP).joinToString(",").reversed()
        return if (value < 0) "-$grouped" else grouped
    }

    fun won(value: Long): String = number(value) + "원"
}
