package com.gijun.commerce.client.web.platform

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import com.gijun.commerce.client.core.platform.EpochClock
import com.gijun.commerce.client.core.platform.KeyValueStore
import kotlin.js.Date
import kotlinx.browser.localStorage
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

object BrowserStorage : KeyValueStore {
    override fun get(key: String): String? = runCatching { localStorage.getItem(key) }.getOrNull()

    override fun put(
        key: String,
        value: String,
    ) {
        try {
            localStorage.setItem(key, value)
        } catch (_: Throwable) {
        }
    }

    override fun remove(key: String) {
        try {
            localStorage.removeItem(key)
        } catch (_: Throwable) {
        }
    }
}

object BrowserClock : EpochClock {
    override fun nowMillis(): Long = Date.now().toLong()
}

private const val DATE_PART_DIGITS = 2
private const val RADIX_HEX = 16

fun newIdempotencyKey(): String {
    val crypto: dynamic = js("globalThis.crypto")
    if (crypto != null && crypto.randomUUID != null) return crypto.randomUUID().unsafeCast<String>()
    return Date.now().toLong().toString(RADIX_HEX) + "-" +
        js("Math.random()")
            .unsafeCast<Double>()
            .toString()
            .substringAfter('.')
}

fun formatDateTime(millis: Long): String {
    val date = Date(millis.toDouble())

    fun two(value: Int): String = value.toString().padStart(DATE_PART_DIGITS, '0')
    return "${date.getFullYear()}.${two(date.getMonth() + 1)}.${two(date.getDate())} ${two(date.getHours())}:${two(date.getMinutes())}"
}

private const val LOCAL_INPUT_LENGTH = 16

fun formatDate(millis: Long): String = formatDateTime(millis).substringBefore(' ')

fun formatPeriod(
    startsAtMillis: Long,
    endsAtMillis: Long,
): String = formatDate(startsAtMillis) + " ~ " + formatDate(endsAtMillis - 1)

fun toLocalInput(millis: Long): String {
    val date = Date(millis.toDouble())

    fun two(value: Int): String = value.toString().padStart(DATE_PART_DIGITS, '0')
    return "${date.getFullYear()}-${two(date.getMonth() + 1)}-${two(date.getDate())}T${two(date.getHours())}:${two(date.getMinutes())}"
}

fun parseLocalInput(value: String): Long? {
    if (value.length < LOCAL_INPUT_LENGTH) return null
    val time = Date(value).getTime()
    return if (time.isNaN()) null else time.toLong()
}

private val mirrorScope = CoroutineScope(Dispatchers.Unconfined)

fun <T> StateFlow<T>.asComposeState(): State<T> {
    val state = mutableStateOf(value)
    mirrorScope.launch { collect { state.value = it } }
    return state
}

suspend fun awaitNextFrame() {
    suspendCancellableCoroutine { continuation ->
        window.requestAnimationFrame { window.requestAnimationFrame { continuation.resumeWith(Result.success(Unit)) } }
    }
}
