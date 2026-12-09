package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun PageHeader(
    title: String,
    sub: String? = null,
    actions: @Composable () -> Unit = {},
) {
    Div({ classes("page-header") }) {
        Div({ classes("page-header-text") }) {
            H1({ classes("page-title") }) { Text(title) }
            if (sub != null) P({ classes("page-sub") }) { Text(sub) }
        }
        Div({ classes("page-actions") }) { actions() }
    }
}
