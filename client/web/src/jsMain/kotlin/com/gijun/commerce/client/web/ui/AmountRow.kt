package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun AmountRow(
    label: String,
    value: String,
    total: Boolean = false,
) {
    Div({
        classes("amount-row")
        if (total) classes("is-total")
    }) {
        Span({ classes("amount-label") }) { Text(label) }
        Span({ classes("amount-value") }) { Text(value) }
    }
}
