package com.gijun.commerce.client.web.platform

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import com.gijun.commerce.client.core.platform.EpochClock
import com.gijun.commerce.client.core.platform.KeyValueStore
import kotlin.js.Date
import kotlinx.browser.localStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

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

private val mirrorScope = CoroutineScope(Dispatchers.Unconfined)

fun <T> StateFlow<T>.asComposeState(): State<T> {
    val state = mutableStateOf(value)
    mirrorScope.launch { collect { state.value = it } }
    return state
}
