package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun Spinner(label: String) {
    Span({
        classes("spinner")
        attr("role", "status")
    }) {
        Icon("loader-circle", "spinner-icon")
        Span { Text(label) }
    }
}
