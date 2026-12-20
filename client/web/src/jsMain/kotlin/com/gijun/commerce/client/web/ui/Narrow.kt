package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.browser.window
import org.w3c.dom.events.Event

private const val NARROW_QUERY = "(max-width: 768px)"

@Composable
fun rememberNarrow(): Boolean {
    val media = remember { window.matchMedia(NARROW_QUERY) }
    var narrow by remember { mutableStateOf(media.matches) }
    DisposableEffect(media) {
        val listener: (Event) -> Unit = { narrow = media.matches }
        media.addEventListener("change", listener)
        onDispose { media.removeEventListener("change", listener) }
    }
    return narrow
}
