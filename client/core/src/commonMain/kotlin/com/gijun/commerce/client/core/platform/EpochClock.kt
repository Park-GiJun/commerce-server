package com.gijun.commerce.client.core.platform

fun interface EpochClock {
    fun nowMillis(): Long
}
