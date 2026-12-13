package com.gijun.commerce.client.web.feature.support

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.nav.Route
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.core.text.SupportText
import com.gijun.commerce.client.web.ui.AppLink
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun SupportCrumbs(
    last: String? = null,
    lastUrl: String? = null,
) {
    Nav({
        classes("breadcrumb")
        attr("aria-label", "지금 위치")
    }) {
        Ol {
            Li { AppLink(Route.MAIN_URL) { Text(DisplayText.MAIN) } }
            if (last == null) {
                Li { Span({ attr("aria-current", "page") }) { Text(SupportText.SUPPORT) } }
            } else {
                Li { AppLink(Route.SUPPORT_URL) { Text(SupportText.SUPPORT) } }
                Li {
                    if (lastUrl == null) {
                        Span({ attr("aria-current", "page") }) { Text(last) }
                    } else {
                        AppLink(lastUrl) { Text(last) }
                    }
                }
            }
        }
    }
}
