package com.gijun.commerce.client.web.feature.display

import androidx.compose.runtime.Composable
import com.gijun.commerce.client.core.model.Promotion
import com.gijun.commerce.client.core.text.DisplayText
import com.gijun.commerce.client.web.ui.Icon
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun StripNotice(strip: Promotion) {
    Div({
        classes("strip")
        attr("role", "note")
        attr("aria-label", DisplayText.STRIP_LABEL)
    }) {
        DisplayLink(strip.linkUrl, "strip-inner") {
            Span({ classes("strip-text") }) { Text(strip.title) }
            if (strip.linkUrl != null) Icon("chevron-right")
        }
    }
}
