package com.gijun.commerce.client.web.feature.admin

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
fun PanelHint(text: String) {
    P({ classes("cart-hint") }) { Text(text) }
}
