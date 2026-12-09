package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun StateBlock(
    icon: String,
    title: String,
    body: String,
    danger: Boolean = false,
    action: @Composable () -> Unit = {},
) {
    Div({
        classes("state")
        if (danger) classes("is-danger")
        attr("role", if (danger) "alert" else "status")
    }) {
        Icon(icon, "ds-icon-xl", "state-icon")
        P({ classes("state-title") }) { Text(title) }
        P({ classes("state-body") }) { Text(body) }
        action()
    }
}
