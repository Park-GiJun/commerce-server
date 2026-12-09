package com.gijun.commerce.client.web.app

import com.gijun.commerce.client.core.store.ThemeMode
import com.gijun.commerce.client.core.store.ThemeStore
import com.gijun.commerce.client.web.platform.BrowserStorage
import com.gijun.commerce.client.web.platform.asComposeState
import kotlinx.browser.document

object Theme {
    private const val ATTRIBUTE = "data-theme"

    private val store = ThemeStore(BrowserStorage)
    private val mode = store.mode.asComposeState()

    val isDark: Boolean get() = mode.value == ThemeMode.DARK

    fun start() {
        document.documentElement?.setAttribute(ATTRIBUTE, store.mode.value.stored)
    }

    fun toggle() {
        document.documentElement?.setAttribute(ATTRIBUTE, store.toggle().stored)
    }
}
