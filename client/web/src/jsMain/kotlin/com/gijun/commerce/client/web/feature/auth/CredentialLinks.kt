package com.gijun.commerce.client.web.feature.auth

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@Composable
internal fun CredentialLinks(
    label: String,
    links: @Composable () -> Unit,
) {
    P({ classes("login-switch") }) {
        Text(label)
        links()
    }
}
