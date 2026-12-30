package com.gijun.commerce.client.web.feature.common

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.text.UiText
import com.gijun.commerce.client.web.ui.AppLink
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun AreaHead(
    title: String,
    sub: String? = null,
    moreUrl: String? = null,
) {
    Div({ classes("display-area-head") }) {
        H2({ classes("display-area-title") }) { Text(title) }
        if (sub != null) P({ classes("display-area-sub") }) { Text(sub) }
        if (moreUrl != null) {
            AppLink(moreUrl, "card-more", "display-area-more") {
                Span({ classes("sr-only") }) { Text("$title ") }
                Span { Text(UiText.MORE) }
                Icon("chevron-right")
            }
        }
    }
}
