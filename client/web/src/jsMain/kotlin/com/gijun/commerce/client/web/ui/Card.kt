package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Text

@Composable
fun Card(
    title: String? = null,
    vararg classNames: String,
    content: @Composable () -> Unit,
) {
    Section({ classes("card", *classNames) }) {
        if (title != null) {
            Div({ classes("card-head") }) {
                H2({ classes("card-title") }) { Text(title) }
            }
        }
        content()
    }
}
