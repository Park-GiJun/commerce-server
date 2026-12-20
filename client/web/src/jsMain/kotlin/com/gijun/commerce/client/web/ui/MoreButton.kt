package com.gijun.commerce.client.web.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.Div

@Composable
fun MoreButton(
    label: String,
    loading: Boolean,
    onClick: () -> Unit,
) {
    Div({ classes("more") }) {
        Button(label, ButtonVariant.Secondary, icon = "chevron-down", enabled = !loading, onClick = onClick)
    }
}
