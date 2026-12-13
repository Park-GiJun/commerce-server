package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun SupportShortcuts() {
    Nav({
        classes("support-shortcuts")
        attr("aria-label", SupportText.SHORTCUTS)
    }) {
        Shortcut(Route.ORDERS_URL, "truck", SupportText.SHORTCUT_ORDERS, SupportText.SHORTCUT_ORDERS_BODY)
        Shortcut(Route.FAQ_URL, "circle-help", SupportText.FAQ, SupportText.SHORTCUT_FAQ_BODY)
        Shortcut(Route.NOTICES_URL, "bell", SupportText.NOTICES, SupportText.SHORTCUT_NOTICES_BODY)
    }
}

@Composable
private fun Shortcut(
    url: String,
    icon: String,
    title: String,
    body: String,
) {
    AppLink(url, "support-shortcut") {
        Icon(icon, "ds-icon-lg", "support-shortcut-icon")
        Span({ classes("support-shortcut-text") }) {
            Span({ classes("support-shortcut-title") }) { Text(title) }
            Span({ classes("support-shortcut-body") }) { Text(body) }
        }
    }
}
