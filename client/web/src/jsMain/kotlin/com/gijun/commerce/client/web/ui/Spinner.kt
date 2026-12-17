package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val SLOW_MILLIS = 180L

@Composable
fun Spinner(label: String) {
    val slow = rememberSlow(true)
    Span({
        classes("spinner")
        if (!slow) classes("is-waiting")
        attr("role", "status")
    }) {
        Icon("loader-circle", "spinner-icon")
        Span { Text(label) }
    }
}

@Composable
fun rememberSlow(busy: Boolean): Boolean {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(busy) {
        if (busy) delay(SLOW_MILLIS)
        slow = busy
    }
    return busy && slow
}
