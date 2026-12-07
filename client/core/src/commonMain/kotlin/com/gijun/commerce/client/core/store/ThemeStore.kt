package com.gijun.commerce.client.core.store

import com.gijun.commerce.client.core.platform.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(
    val stored: String,
) {
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        val DEFAULT = LIGHT

        fun of(stored: String?): ThemeMode? = entries.firstOrNull { it.stored == stored }
    }
}

class ThemeStore(
    private val storage: KeyValueStore,
) {
    private val current = MutableStateFlow(ThemeMode.of(storage.get(StorageKeys.THEME)) ?: ThemeMode.DEFAULT)

    val mode: StateFlow<ThemeMode> = current.asStateFlow()

    fun toggle(): ThemeMode {
        val next = if (current.value == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        storage.put(StorageKeys.THEME, next.stored)
        current.value = next
        return next
    }
}
