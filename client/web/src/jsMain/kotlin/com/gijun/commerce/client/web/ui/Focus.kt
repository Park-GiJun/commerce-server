package com.gijun.commerce.client.web.ui

import com.gijun.commerce.client.web.platform.awaitNextFrame
import kotlinx.browser.document
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLElement

fun focusById(id: String) {
    document.getElementById(id).unsafeCast<HTMLElement?>()?.focus()
}

fun CoroutineScope.focusSoon(id: String) {
    launch {
        awaitNextFrame()
        focusById(id)
    }
}
