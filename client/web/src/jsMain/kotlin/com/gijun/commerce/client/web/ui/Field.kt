package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun Field(
    term: String,
    value: String,
    mono: Boolean = false,
) {
    Div({ classes("field-row") }) {
        Span({ classes("field-term") }) { Text(term) }
        Span({
            classes("field-value")
            if (mono) classes("is-mono")
        }) { Text(value) }
    }
}
